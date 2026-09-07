package com.library.model;

import java.time.LocalDateTime;

/** One immutable line in the audit trail. Every write in the system produces one. */
public class AuditEntry {

    private String id;
    private LocalDateTime at = LocalDateTime.now();
    private String actorId;
    private String action;
    private String entity;
    private String entityId;
    private String detail = "";

    public AuditEntry() { }

    public AuditEntry(String id, String actorId, String action, String entity, String entityId, String detail) {
        this.id = id;
        this.actorId = actorId;
        this.action = action;
        this.entity = entity;
        this.entityId = entityId;
        this.detail = detail;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public LocalDateTime getAt() { return at; }
    public void setAt(LocalDateTime at) { this.at = at; }

    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getEntity() { return entity; }
    public void setEntity(String entity) { this.entity = entity; }

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail == null ? "" : detail; }
}
