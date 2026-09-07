package com.library.service;

import com.library.model.AuditEntry;
import com.library.repository.AuditRepository;
import com.library.util.AppLogger;

import java.util.List;

/** Records an immutable trail of every write performed through the services. */
public class AuditService {

    private final AuditRepository repository;

    public AuditService(AuditRepository repository) { this.repository = repository; }

    public void record(String actorId, String action, String entity, String entityId, String detail) {
        AuditEntry entry = new AuditEntry(repository.nextId(), actorId, action, entity, entityId, detail);
        repository.save(entry);
        AppLogger.info(String.format("%s %s %s(%s) %s",
                actorId == null ? "system" : actorId, action, entity, entityId, detail));
    }

    public List<AuditEntry> latest(int limit) { return repository.latest(limit); }

    public List<AuditEntry> all() { return repository.findAll(); }

    public long count() { return repository.count(); }
}
