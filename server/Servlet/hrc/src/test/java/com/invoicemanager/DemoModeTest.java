package com.invoicemanager;

import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** DB_INIT_SCRIPTS (used by the live demo) loads data into an empty database at startup. */
class DemoModeTest {

    private static Tomcat tomcat;
    private static String base;

    @BeforeAll
    static void start() throws Exception {
        Path seed = Files.createTempFile("demo-seed", ".sql");
        Files.writeString(seed, """
                -- two invoices, the same shape build_seed.py writes
                INSERT INTO invoice (business_code, cust_number, name_customer, clear_date, business_year, doc_id,
                    posting_date, document_create_date, document_create_date1, due_in_date, invoice_currency,
                    document_type, posting_id, area_business, total_open_amount, baseline_create_date,
                    cust_payment_terms, invoice_id, isOpen) VALUES
                ('U001', '0200769623', 'WAL-MAR corp', '2020-02-11', 2020, '1930438491', '2020-01-26', '2020-01-25',
                    '2020-01-26', '2020-02-10', 'USD', 'RV', 1, NULL, 54273.28, '2020-01-26', 'NAH4', 1930438491, 0),
                ('CA02', 'CCCA02', 'SYSC llc', NULL, 2020, '2960623488', '2020-03-30', '2020-03-30',
                    '2020-03-30', '2020-04-10', 'CAD', 'RV', 1, NULL, 2309.79, '2020-03-31', 'CA10', 2960623488, 1);
                """);

        System.setProperty("DB_URL", "jdbc:h2:mem:demomode;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        System.setProperty("DB_USER", "sa");
        System.setProperty("DB_INIT_SCRIPTS", TestSupport.SCHEMA.toAbsolutePath() + "," + seed.toAbsolutePath());

        tomcat = TestSupport.startTomcat();
        base = "http://localhost:" + tomcat.getConnector().getLocalPort() + "/hrc/";
    }

    @AfterAll
    static void stop() throws Exception {
        System.clearProperty("DB_INIT_SCRIPTS");
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    @Test
    void scriptsRunOnceAtStartup() throws Exception {
        HttpResponse<String> count = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(base + "api/CountServlet"))
                        .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, count.statusCode());
        assertEquals("2", count.body());
    }
}
