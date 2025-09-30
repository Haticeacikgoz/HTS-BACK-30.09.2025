package com.siber.siberanaliz.repository.verideposu.iban;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.postgresql.PGConnection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class DinamikSheetTabloOlusturmaRepository {
    private static final String SCHEMA = "baz";

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private DataSource dataSource;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PipedOutputStream startSheetCopy(
            List<String> normalizedHeaders,
            String tableName,
            String sicil,
            String workspaceName,
            String fileName
    ) throws SQLException, IOException {
        String fullName = SCHEMA + "." + tableName;

        // 1) CREATE TABLE DDL ve commit
        StringBuilder ddl = new StringBuilder("CREATE TABLE IF NOT EXISTS ")
                .append(fullName)
                .append(" (id SERIAL PRIMARY KEY, sicil TEXT, workspace_name TEXT, file_name TEXT, table_name TEXT");
        for (String col : normalizedHeaders) {
            ddl.append(", ").append(col).append(" TEXT");
        }
        ddl.append(")");
        em.createNativeQuery(ddl.toString()).executeUpdate();

        // 2) Hazırla Piped stream ve COPY SQL
        List<String> cols = new ArrayList<>(List.of("sicil","workspace_name","file_name","table_name"));
        cols.addAll(normalizedHeaders);
        String copySql = String.format("COPY %s (%s) FROM STDIN WITH (FORMAT CSV)",
                fullName, String.join(", ", cols));

        PipedOutputStream pos = new PipedOutputStream();
        PipedInputStream pis = new PipedInputStream(pos);

        // 3) COPY thread'i, ancak AFTER_COMMIT
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                new Thread(() -> {
                    try (Connection c = dataSource.getConnection()) {
                        c.setAutoCommit(true);
                        PGConnection pg = c.unwrap(PGConnection.class);
                        pg.getCopyAPI().copyIn(copySql, pis);
                    } catch (Exception e) {
                        throw new RuntimeException("COPY failed", e);
                    } finally {
                        try { pis.close(); } catch (IOException ignore) {}
                    }
                }, "copy-" + tableName).start();
            }
        });

        return pos;
    }
}
