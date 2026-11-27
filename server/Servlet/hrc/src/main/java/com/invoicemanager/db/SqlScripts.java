package com.invoicemanager.db;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Runs a .sql file one statement at a time. Lines starting with "--" are
 * comments; a statement ends with a line ending in ';'. The file is streamed,
 * so a large seed file never has to fit in memory at once.
 */
public final class SqlScripts {

    private SqlScripts() {
    }

    /** @return the number of statements executed */
    public static int run(Connection conn, Path script) throws IOException, SQLException {
        int executed = 0;
        StringBuilder statement = new StringBuilder();
        try (BufferedReader reader = Files.newBufferedReader(script, StandardCharsets.UTF_8);
             Statement st = conn.createStatement()) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                    continue;
                }
                statement.append(line).append('\n');
                if (trimmed.endsWith(";")) {
                    st.execute(statement.substring(0, statement.lastIndexOf(";")));
                    statement.setLength(0);
                    executed++;
                }
            }
            if (!statement.toString().isBlank()) {
                st.execute(statement.toString());
                executed++;
            }
        }
        return executed;
    }
}
