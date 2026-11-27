package com.invoicemanager;

import com.invoicemanager.dao.InvoiceDao;
import com.invoicemanager.model.Invoice;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Loads a seed file produced by server/database/build_seed.py and checks the
 * DAO reads it correctly. Opt-in because the full file is ~10 MB:
 *   mvn test -Dseed.file=../../database/seed.sql -Dseed.rows=48839
 */
@EnabledIfSystemProperty(named = "seed.file", matches = ".+")
class SeedScriptTest {

    @Test
    void seedLoadsAndIsQueryable() throws Exception {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:seedtest;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        try (Connection conn = ds.getConnection()) {
            TestSupport.runScript(conn, TestSupport.SCHEMA);
            TestSupport.runScript(conn, Path.of(System.getProperty("seed.file")));
        }

        InvoiceDao dao = new InvoiceDao(ds);
        InvoiceDao.Search all = new InvoiceDao.Search(null, null, null, null);
        long rows = dao.count(all);
        String expected = System.getProperty("seed.rows");
        if (expected != null) {
            assertEquals(Long.parseLong(expected), rows);
        }
        assertTrue(rows > 0);

        Map<String, Long> currencies = dao.countByCurrency(null);
        assertEquals(rows, currencies.values().stream().mapToLong(Long::longValue).sum());

        List<Invoice> page = dao.search(all, "due_in_date", true, 0, 5);
        assertEquals(5, page.size());
        assertTrue(page.get(0).dueInDate().isAfter(page.get(4).dueInDate().minusDays(1)));

        long open = dao.search(all, "sl_no", false, 0, 500).stream().filter(i -> i.isOpen() == 1).count();
        assertTrue(open > 0, "open invoices (no clear_date) are present");
        System.out.printf("Seed OK: %,d invoices, currencies %s%n", rows, currencies);
    }
}
