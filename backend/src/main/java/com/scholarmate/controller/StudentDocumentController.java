package com.scholarmate.controller;

import com.scholarmate.dto.DocumentLinkResponse;
import com.scholarmate.dto.DocumentResponse;
import com.scholarmate.service.StudentDocumentService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
public class StudentDocumentController {

    private final StudentDocumentService service;

    public StudentDocumentController(StudentDocumentService service) {
        this.service = service;
    }

    @GetMapping("/api/students/me/documents")
    public List<DocumentResponse> list(Authentication authentication) {
        return service.listForEmail(authentication.getName());
    }

    @PostMapping(path = "/api/students/me/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@RequestPart("file") MultipartFile file,
                                   @RequestParam(required = false) String title,
                                   Authentication authentication) {
        return service.uploadForEmail(file, title, authentication.getName());
    }

    @DeleteMapping("/api/students/me/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication authentication) {
        service.deleteForEmail(id, authentication.getName());
    }

    /** A link that opens the document for a few minutes, so it can be shown in a new tab. */
    @PostMapping("/api/students/me/documents/{id}/link")
    public DocumentLinkResponse link(@PathVariable Long id, Authentication authentication) {
        return service.linkForEmail(id, authentication.getName());
    }

    /** Public, but only with a valid signed link from {@link #link}. */
    @GetMapping("/api/documents/{id}/file")
    public ResponseEntity<InputStreamResource> file(@PathVariable Long id,
                                                    @RequestParam long expires,
                                                    @RequestParam String signature) {
        StudentDocumentService.OpenDocument doc = service.open(id, expires, signature);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.contentType()))
                .contentLength(doc.size())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(doc.fileName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("Referrer-Policy", "no-referrer")
                .cacheControl(CacheControl.noStore())
                .body(new InputStreamResource(doc.content()));
    }
}
