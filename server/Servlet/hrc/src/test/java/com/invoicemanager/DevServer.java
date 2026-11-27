package com.invoicemanager;

import org.apache.catalina.startup.Tomcat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Runs the API locally without installing MySQL or Tomcat: embedded Tomcat on
 * http://localhost:8080/hrc backed by an in-memory H2 database (MySQL mode).
 * Data is lost when it stops.
 *
 *   python ../../database/build_seed.py "../../../ML Model/dataset.csv" ../../database/seed.sql
 *   mvn test-compile exec:java -Dseed.file=../../database/seed.sql
 */
public final class DevServer {

    private DevServer() {
    }

    public static void main(String[] args) throws Exception {
        String url = "jdbc:h2:mem:dev;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        System.setProperty("DB_URL", url);
        System.setProperty("DB_USER", "sa");

        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            TestSupport.runScript(conn, TestSupport.SCHEMA);
            String seed = System.getProperty("seed.file");
            if (seed != null && Files.exists(Path.of(seed))) {
                TestSupport.runScript(conn, Path.of(seed));
            } else {
                System.out.println("No -Dseed.file given (or not found): starting with an empty invoice table.");
            }
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM invoice")) {
                rs.next();
                System.out.printf("Loaded %,d invoices.%n", rs.getLong(1));
            }
        }

        int port = Integer.parseInt(System.getProperty("port", "8080"));
        Tomcat tomcat = TestSupport.startTomcat(port);
        System.out.println("API ready at http://localhost:" + port + "/hrc/  (Ctrl+C to stop)");
        tomcat.getServer().await();
    }
}
