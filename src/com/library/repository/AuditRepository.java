package com.library.repository;

import com.library.model.AuditEntry;

import java.util.Comparator;
import java.util.List;

public class AuditRepository extends Repository<AuditEntry> {

    private static final String[] COLUMNS = { "id", "at", "actorId", "action", "entity", "entityId", "detail" };

    public AuditRepository(DataStore store) { super(store, "audit"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return "AU"; }

    @Override protected int idWidth() { return 6; }

    @Override protected String idOf(AuditEntry a) { return a.getId(); }

    @Override protected Row toRow(AuditEntry a) {
        return new Row()
                .put("id", a.getId())
                .put("at", a.getAt())
                .put("actorId", a.getActorId())
                .put("action", a.getAction())
                .put("entity", a.getEntity())
                .put("entityId", a.getEntityId())
                .put("detail", a.getDetail());
    }

    @Override protected AuditEntry fromRow(Row r) {
        AuditEntry a = new AuditEntry();
        a.setId(r.str("id"));
        a.setAt(r.dateTime("at"));
        a.setActorId(r.str("actorId"));
        a.setAction(r.str("action"));
        a.setEntity(r.str("entity"));
        a.setEntityId(r.str("entityId"));
        a.setDetail(r.str("detail"));
        return a;
    }

    public List<AuditEntry> latest(int limit) {
        return stream()
                .sorted(Comparator.comparing(AuditEntry::getAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .toList();
    }
}
