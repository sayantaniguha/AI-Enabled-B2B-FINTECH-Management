package com.invoicemanager;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** End-to-end tests: HTTP request -> servlet -> DAO -> database, as the dashboard calls them. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiTest {

    private static final String DB_URL = "jdbc:h2:mem:apitest;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    private static final String DASHBOARD = "http://localhost:3000";

    private static Tomcat tomcat;
    private static String base;
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    record Reply(int status, String body, HttpResponse<String> raw) {
        JsonObject obj() {
            return JsonParser.parseString(body).getAsJsonObject();
        }

        JsonArray arr() {
            return JsonParser.parseString(body).getAsJsonArray();
        }
    }

    @BeforeAll
    static void start() throws Exception {
        System.setProperty("DB_URL", DB_URL);
        System.setProperty("DB_USER", "sa");
        System.setProperty("CORS_ALLOWED_ORIGINS", DASHBOARD);

        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "");
             Statement st = conn.createStatement()) {
            TestSupport.runScript(conn, TestSupport.SCHEMA);
            String cols = "INSERT INTO invoice (business_code, cust_number, name_customer, clear_date, business_year, doc_id, "
                    + "posting_date, document_create_date, document_create_date1, due_in_date, invoice_currency, document_type, "
                    + "posting_id, total_open_amount, baseline_create_date, cust_payment_terms, invoice_id, isOpen) VALUES ";
            st.execute(cols + "('U001','0200769623','WAL-MAR corp','2020-02-11',2020,'1930438491','2020-01-26','2020-01-25',"
                    + "'2020-01-26','2020-02-10','USD','RV',1,54273.28,'2020-01-26','NAH4',1930438491,0)");
            st.execute(cols + "('CA02','CCCA02','SYSC llc',NULL,2020,'2960623488','2020-03-30','2020-03-30',"
                    + "'2020-03-30','2020-04-10','CAD','RV',1,2309.79,'2020-03-31','CA10',2960623488,1)");
            st.execute(cols + "('U001','0200980828','BEN E','2019-08-08',2019,'1929646410','2019-07-22','2019-07-22',"
                    + "'2019-07-22','2019-08-11','USD','RV',1,79656.60,'2019-07-22','NAD1',1929646410,0)");
        }

        tomcat = TestSupport.startTomcat();
        base = "http://localhost:" + tomcat.getConnector().getLocalPort() + "/hrc/";
    }

    @AfterAll
    static void stop() throws Exception {
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    private static Reply post(String path, String form, String... headers) throws Exception {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form));
        if (headers.length > 0) {
            req.headers(headers);
        }
        HttpResponse<String> resp = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString());
        return new Reply(resp.statusCode(), resp.body(), resp);
    }

    private static Reply send(String method, String path, String... headers) throws Exception {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (headers.length > 0) {
            req.headers(headers);
        }
        HttpResponse<String> resp = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString());
        return new Reply(resp.statusCode(), resp.body(), resp);
    }

    private static JsonArray load(String form) throws Exception {
        Reply r = post("api/load", form);
        assertEquals(200, r.status(), r.body());
        return r.obj().getAsJsonArray("data");
    }

    // ---- reads ---------------------------------------------------------------------------------

    @Test
    @Order(1)
    void healthReportsDatabaseUp() throws Exception {
        Reply r = send("GET", "api/health");
        assertEquals(200, r.status());
        assertEquals("up", r.obj().get("database").getAsString());
    }

    @Test
    @Order(2)
    void loadReturnsRowsInTheShapeTheDashboardReads() throws Exception {
        Reply r = post("api/load", "offset=0&limit=10&order_by_column=sl_no&sort_desc=false&doc_id=&cust_number=&invoice_id=&business_year=");
        assertEquals(200, r.status(), r.body());
        JsonObject body = r.obj();
        assertEquals(0, body.get("code").getAsInt());
        assertEquals(3, body.get("count").getAsInt());

        JsonObject first = body.getAsJsonArray("data").get(0).getAsJsonObject();
        assertEquals(1, first.get("sl_no").getAsInt());
        assertEquals("0200769623", first.get("cust_number").getAsString());
        JsonObject due = first.getAsJsonObject("due_in_date");
        assertEquals(2020, due.get("year").getAsInt());
        assertEquals(2, due.get("month").getAsInt());
        assertEquals(10, due.get("day").getAsInt());
        assertEquals(0, first.get("isOpen").getAsInt());
        assertEquals(54273.28, first.get("total_open_amount").getAsDouble());
        assertTrue(first.get("predicted").isJsonNull());

        // Customer numbers with letters load fine (the old code stored them as a Java long)
        JsonObject second = body.getAsJsonArray("data").get(1).getAsJsonObject();
        assertEquals("CCCA02", second.get("cust_number").getAsString());
        assertTrue(second.get("clear_date").isJsonNull());
    }

    @Test
    @Order(3)
    void loadFiltersSortsAndPages() throws Exception {
        assertEquals(1, load("business_year=2019").size());
        assertEquals(1, load("buisness_year=2019").size(), "old misspelled parameter still accepted");
        assertEquals(1, load("cust_number=CCCA").size());
        assertEquals(1, load("doc_id=1930").size());
        assertEquals(1, load("invoice_id=1929646410").size());
        assertEquals(0, load("doc_id=19%25").size(), "a % typed by the user is literal, not a wildcard");

        JsonArray byAmount = load("order_by_column=total_open_amount&sort_desc=true");
        assertEquals("1929646410", byAmount.get(0).getAsJsonObject().get("doc_id").getAsString());

        JsonArray page = load("limit=1&offset=1");
        assertEquals(1, page.size());
        assertEquals(2, page.get(0).getAsJsonObject().get("sl_no").getAsInt());
    }

    @Test
    @Order(4)
    void loadRejectsBadInputWithoutTouchingTheDatabase() throws Exception {
        Reply injection = post("api/load", "order_by_column=sl_no%3B+DROP+TABLE+invoice");
        assertEquals(400, injection.status());
        assertEquals(1, injection.obj().get("code").getAsInt());
        assertEquals(400, post("api/load", "limit=0").status());
        assertEquals(400, post("api/load", "limit=100000").status());
        assertEquals(400, post("api/load", "invoice_id=abc").status());
        assertEquals("3", post("api/CountServlet", "").body(), "table still intact");
    }

    @Test
    @Order(5)
    void countHonoursFilters() throws Exception {
        assertEquals("3", post("api/CountServlet", "").body());
        assertEquals("2", post("api/CountServlet", "business_year=2020").body());
    }

    @Test
    @Order(6)
    void pieChartCountsByCurrencyWithBoundParameter() throws Exception {
        JsonObject all = post("api/PieChart", "invoice_curr=").obj();
        assertEquals(1, all.get("CAD").getAsInt());
        assertEquals(2, all.get("USD").getAsInt());

        JsonObject usd = post("api/PieChart", "invoice_curr=usd").obj();
        assertEquals(1, usd.size());
        assertEquals(2, usd.get("USD").getAsInt());

        // Previously pasted into the SQL text; now just a value that matches nothing
        Reply quote = post("api/PieChart", "invoice_curr=%22+O");
        assertEquals(200, quote.status());
        assertEquals(0, quote.obj().size());
        assertEquals(400, post("api/PieChart", "invoice_curr=USD%22+OR+%221%22%3D%221").status());
    }

    @Test
    @Order(7)
    void analyticsGroupsByBusinessWithOptionalDateRanges() throws Exception {
        JsonArray all = post("Combined", "from_cl=&to_cl=&from_due=&to_due=&from_base=&to_base=").arr();
        assertEquals(2, all.size());
        JsonObject ca02 = all.get(0).getAsJsonObject();
        assertEquals("CA02", ca02.get("business_code").getAsString());
        assertEquals(1, ca02.get("no_of_cust").getAsInt(), "unpaid invoices are no longer dropped");
        JsonObject u001 = all.get(1).getAsJsonObject();
        assertEquals(2, u001.get("no_of_cust").getAsInt());
        assertEquals(133929.88, u001.get("total_open_amount").getAsDouble(), 0.001);

        JsonArray cleared2020 = post("Combined", "from_cl=2020-01-01&to_cl=2020-12-31").arr();
        assertEquals(1, cleared2020.size());
        assertEquals(54273.28, cleared2020.get(0).getAsJsonObject().get("total_open_amount").getAsDouble(), 0.001);

        assertEquals(400, post("Combined", "from_due=31-12-2020").status());
    }

    // ---- writes --------------------------------------------------------------------------------

    private static final String NEW_INVOICE = "business_code=U001&cust_number=0200769623&business_year=&doc_id=1930999999"
            + "&posting_date=2020-04-01&document_create_date=2020-04-01&document_create_date1=2020-04-01"
            + "&due_in_date=2020-04-16&invoice_currency=USD&document_type=RV&posting_id=1&total_open_amount=1250.50"
            + "&baseline_create_date=2020-04-01&cust_payment_terms=NAH4&invoice_id=&clear_date=";

    @Test
    @Order(10)
    void addCreatesAnOpenInvoice() throws Exception {
        Reply r = post("api/add", NEW_INVOICE);
        assertEquals(200, r.status(), r.body());
        assertEquals(4, r.obj().get("sl_no").getAsInt());

        JsonObject row = load("doc_id=1930999999").get(0).getAsJsonObject();
        assertEquals(1, row.get("isOpen").getAsInt(), "no clear_date means still open");
        assertEquals(2020, row.get("business_year").getAsInt(), "defaults to the posting year");
        assertEquals(1930999999L, row.get("invoice_id").getAsLong(), "defaults to doc_id");
        assertEquals("4", post("api/CountServlet", "").body());
    }

    @Test
    @Order(11)
    void addRejectsDuplicatesAndInvalidInput() throws Exception {
        Reply dup = post("api/add", NEW_INVOICE);
        assertEquals(409, dup.status());
        assertTrue(dup.obj().get("message").getAsString().contains("already exists"));

        Reply missing = post("api/add", NEW_INVOICE.replace("due_in_date=2020-04-16", "due_in_date="));
        assertEquals(400, missing.status());
        assertTrue(missing.obj().get("message").getAsString().contains("due_in_date"));

        String fresh = NEW_INVOICE.replace("1930999999", "1930888888");
        assertEquals(400, post("api/add", fresh.replace("1250.50", "-5")).status());
        assertEquals(400, post("api/add", fresh.replace("2020-04-16", "2020-03-01")).status(), "due before creation");
        assertEquals(400, post("api/add", fresh.replace("currency=USD", "currency=DOLLARS")).status());
        assertEquals("4", post("api/CountServlet", "").body());
    }

    @Test
    @Order(12)
    void updateChangesCurrencyAndTerms() throws Exception {
        Reply r = post("api/update", "sl_no=4&invoice_currency=cad&cust_payment_terms=NAA8");
        assertEquals(200, r.status(), r.body());
        JsonObject row = load("doc_id=1930999999").get(0).getAsJsonObject();
        assertEquals("CAD", row.get("invoice_currency").getAsString());
        assertEquals("NAA8", row.get("cust_payment_terms").getAsString());

        assertEquals(400, post("api/update", "sl_no=999&invoice_currency=USD&cust_payment_terms=NAA8").status());
        assertEquals(400, post("api/update", "sl_no=4&invoice_currency=USD&cust_payment_terms=").status());
    }

    @Test
    @Order(13)
    void predictStoresDateAndBucket() throws Exception {
        Reply r = post("api/Predict", "sl_no=4.0&aging_bucket=1-15&predicted=2020-04-18");
        assertEquals(200, r.status(), r.body());
        JsonObject row = load("doc_id=1930999999").get(0).getAsJsonObject();
        assertEquals("2020-04-18", row.get("predicted").getAsString(), "plain text, as the grid prints it");
        assertEquals("1-15", row.get("aging_bucket").getAsString());

        assertEquals(400, post("api/Predict", "sl_no=4&predicted=18/04/2020").status());
    }

    @Test
    @Order(14)
    void deleteAcceptsQsArrayFormatAndIsSoft() throws Exception {
        Reply r = post("api/delete", "sl_no%5B0%5D=4&sl_no%5B1%5D=2");
        assertEquals(200, r.status(), r.body());
        assertEquals(2, r.obj().get("deleted").getAsInt());
        assertEquals("2", post("api/CountServlet", "").body());
        assertNull(post("api/PieChart", "").obj().get("CAD"), "deleted rows drop out of the charts");

        assertEquals(0, post("api/delete", "sl_no=4").obj().get("deleted").getAsInt());
        assertEquals(1, post("api/delete", "sl_no=3").obj().get("deleted").getAsInt());
        assertEquals(400, post("api/delete", "").status());
        assertEquals(400, post("api/update", "sl_no=3&invoice_currency=USD&cust_payment_terms=NAA8").status(),
                "deleted invoices can't be edited");
    }

    // ---- HTTP behaviour ------------------------------------------------------------------------

    @Test
    @Order(20)
    void writeEndpointsRejectGet() throws Exception {
        assertEquals(405, send("GET", "api/add").status());
        assertEquals(405, send("GET", "api/delete").status());
    }

    @Test
    @Order(21)
    void corsAllowsOnlyTheDashboardOrigin() throws Exception {
        Reply allowed = post("api/CountServlet", "", "Origin", DASHBOARD);
        assertEquals(DASHBOARD, allowed.raw().headers().firstValue("Access-Control-Allow-Origin").orElse(null));

        Reply other = post("api/CountServlet", "", "Origin", "https://evil.example");
        assertFalse(other.raw().headers().firstValue("Access-Control-Allow-Origin").isPresent());

        Reply preflight = send("OPTIONS", "api/add", "Origin", DASHBOARD, "Access-Control-Request-Method", "POST");
        assertEquals(204, preflight.status());
    }

    @Test
    @Order(22)
    void landingPageIsServed() throws Exception {
        Reply r = send("GET", "");
        assertEquals(200, r.status());
        assertTrue(r.body().contains("B2B Invoice Management API"));
    }

    @Test
    @Order(23)
    void errorsDoNotLeakSqlDetails() throws Exception {
        try (Connection conn = DriverManager.getConnection(DB_URL, "sa", "");
             Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE invoice RENAME TO invoice_tmp");
            try {
                Reply r = post("api/CountServlet", "");
                assertEquals(500, r.status());
                JsonElement message = r.obj().get("message");
                assertEquals("Database error", message.getAsString());
            } finally {
                st.execute("ALTER TABLE invoice_tmp RENAME TO invoice");
            }
        }
    }
}
