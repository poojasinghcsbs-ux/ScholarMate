package com.scholarmate.dto;

/** Tick a checklist item, and optionally attach a document from the locker (which also ticks it). */
public record ChecklistUpdateRequest(boolean ready, Long documentId) {
}
