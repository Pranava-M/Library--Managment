package com.library.service;

import com.library.repository.DataStore;
import com.library.util.Dates;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

/** Snapshot and restore of the whole data directory. */
public class BackupService {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final DataStore store;
    private final AuditService audit;

    public BackupService(DataStore store, AuditService audit) {
        this.store = store;
        this.audit = audit;
    }

    public Path backup(String actorId) {
        Path target = Path.of("backups", "backup-" + Dates.now().format(STAMP));
        store.backupTo(target);
        audit.record(actorId, "BACKUP", "System", "-", "Snapshot written to " + target);
        return target;
    }

    public void restore(Path folder, String actorId) {
        store.restoreFrom(folder);
        audit.record(actorId, "RESTORE", "System", "-", "Restored from " + folder);
    }
}
