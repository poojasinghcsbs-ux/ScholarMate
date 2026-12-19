package com.scholarmate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One document an application needs, and whether the student has it ready. */
@Embeddable
public class ChecklistItem {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private boolean ready;

    /** A document from the student's locker attached to this item, if any. */
    @Column(name = "document_id")
    private Long documentId;

    protected ChecklistItem() {
    }

    public ChecklistItem(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public boolean isReady() { return ready; }
    public Long getDocumentId() { return documentId; }

    /** A copy with new values. An attached document means the item is ready. */
    ChecklistItem with(boolean ready, Long documentId) {
        ChecklistItem copy = new ChecklistItem(name);
        copy.documentId = documentId;
        copy.ready = ready || documentId != null;
        return copy;
    }
}
