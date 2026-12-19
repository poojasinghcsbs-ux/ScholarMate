package com.scholarmate.service;

import com.scholarmate.documents.DocumentStorage;
import com.scholarmate.documents.FileTypes;
import com.scholarmate.dto.DocumentLinkResponse;
import com.scholarmate.dto.DocumentResponse;
import com.scholarmate.entity.StudentDocument;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.exception.BadRequestException;
import com.scholarmate.exception.ConflictException;
import com.scholarmate.exception.FileTooLargeException;
import com.scholarmate.exception.LinkExpiredException;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.StudentDocumentRepository;
import com.scholarmate.security.DocumentLinkSigner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A student's document locker. Uploads are checked by their bytes, limited in size and number,
 * and stored under random names. Files are opened only through short-lived signed links.
 */
@Service
public class StudentDocumentService {

    public static final long MAX_BYTES = 5L * 1024 * 1024;
    public static final int MAX_DOCUMENTS = 25;

    private static final Logger log = LoggerFactory.getLogger(StudentDocumentService.class);

    private final StudentDocumentRepository repository;
    private final ScholarshipApplicationRepository applications;
    private final StudentProfileService profiles;
    private final DocumentStorage storage;
    private final DocumentLinkSigner signer;
    private final Clock clock;

    public StudentDocumentService(StudentDocumentRepository repository,
                                  ScholarshipApplicationRepository applications,
                                  StudentProfileService profiles,
                                  DocumentStorage storage,
                                  DocumentLinkSigner signer,
                                  Clock clock) {
        this.repository = repository;
        this.applications = applications;
        this.profiles = profiles;
        this.storage = storage;
        this.signer = signer;
        this.clock = clock;
    }

    /** An open file and how to serve it. The caller closes {@code content}. */
    public record OpenDocument(String fileName, String contentType, long size, InputStream content) {
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listForEmail(String email) {
        StudentProfile student = profiles.findByEmail(email);
        return repository.findByStudentIdOrderByUploadedAtDesc(student.getId()).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional
    public DocumentResponse uploadForEmail(MultipartFile file, String title, String email) {
        StudentProfile student = profiles.findByEmail(email);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("file", "The file is empty. Choose another one.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new FileTooLargeException("Files can be at most 5 MB.");
        }
        if (repository.countByStudentId(student.getId()) >= MAX_DOCUMENTS) {
            throw new ConflictException("You can keep up to " + MAX_DOCUMENTS
                    + " documents. Delete one you no longer need to upload another.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String contentType = FileTypes.detect(Arrays.copyOf(bytes, Math.min(bytes.length, FileTypes.HEADER_LENGTH)))
                .orElseThrow(() -> new BadRequestException("file", "Upload a PDF, JPG or PNG file."));
        String fileName = cleanFileName(file.getOriginalFilename());
        String cleanTitle = title == null || title.isBlank() ? stem(fileName) : title.trim();
        if (cleanTitle.length() > 120) {
            throw new BadRequestException("title", "Use at most 120 characters.");
        }

        String key = UUID.randomUUID().toString().replace("-", "");
        try {
            storage.save(key, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // If the database row isn't saved after all, don't leave the file behind.
        afterTransaction(committed -> {
            if (!committed) {
                deleteQuietly(key);
            }
        });
        StudentDocument saved = repository.save(new StudentDocument(student, cleanTitle, fileName, contentType,
                bytes.length, key, clock.instant()));
        return DocumentResponse.from(saved);
    }

    /** Deletes the document; checklist items it was attached to become not ready. */
    @Transactional
    public void deleteForEmail(Long id, String email) {
        StudentProfile student = profiles.findByEmail(email);
        StudentDocument document = owned(id, student);
        applications.findByStudentIdOrderByCreatedAtDesc(student.getId())
                .forEach(application -> application.detachDocument(id));
        repository.delete(document);
        String key = document.getStorageKey();
        afterTransaction(committed -> {
            if (committed) {
                deleteQuietly(key);
            }
        });
    }

    @Transactional(readOnly = true)
    public DocumentLinkResponse linkForEmail(Long id, String email) {
        StudentDocument document = owned(id, profiles.findByEmail(email));
        DocumentLinkSigner.SignedLink link = signer.sign(document.getId());
        return new DocumentLinkResponse(
                "/api/documents/" + document.getId() + "/file?expires=" + link.expires() + "&signature=" + link.signature(),
                Instant.ofEpochSecond(link.expires()));
    }

    /** Opens a document from a signed link. Any bad, expired or stale link gets the same answer. */
    @Transactional(readOnly = true)
    public OpenDocument open(Long id, long expires, String signature) {
        if (!signer.isValid(id, expires, signature)) {
            throw new LinkExpiredException();
        }
        StudentDocument document = repository.findById(id).orElseThrow(LinkExpiredException::new);
        try {
            return new OpenDocument(document.getOriginalFilename(), document.getContentType(),
                    document.getSizeBytes(), storage.open(document.getStorageKey()));
        } catch (IOException e) {
            log.error("Document {} is in the database but its file can't be read", id, e);
            throw new LinkExpiredException();
        }
    }

    private StudentDocument owned(Long id, StudentProfile student) {
        return repository.findByIdAndStudentId(id, student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
    }

    private void deleteQuietly(String key) {
        try {
            storage.delete(key);
        } catch (IOException e) {
            log.warn("Couldn't delete stored file {}", key, e);
        }
    }

    private static void afterTransaction(Consumer<Boolean> action) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                action.accept(status == STATUS_COMMITTED);
            }
        });
    }

    /** Only the last part of the name the browser sent, without control characters or quotes. */
    static String cleanFileName(String original) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}\"<>]", "")
                .trim();
        if (name.length() > 200) {
            name = name.substring(name.length() - 200);
        }
        return name.isEmpty() ? "document" : name;
    }

    private static String stem(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String stem = dot > 0 ? fileName.substring(0, dot) : fileName;
        return stem.length() > 120 ? stem.substring(0, 120) : stem;
    }
}
