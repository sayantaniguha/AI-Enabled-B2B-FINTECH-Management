package com.invoicemanager.web;

import com.invoicemanager.Config;
import com.invoicemanager.db.Database;
import com.invoicemanager.db.SqlScripts;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.nio.file.Path;
import java.sql.Connection;
import java.util.logging.Logger;

/**
 * Optionally loads data at startup, and closes the connection pool when the
 * app is undeployed or Tomcat stops.
 *
 * Demo mode: set DB_INIT_SCRIPTS to a comma-separated list of .sql files (for
 * example schema.sql,seed.sql) and they run once when the app starts. The live
 * demo uses this to fill an in-memory database on every start.
 */
@WebListener
public class AppLifecycle implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(AppLifecycle.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        String scripts = Config.get("DB_INIT_SCRIPTS", null);
        if (scripts == null) {
            return;
        }
        try (Connection conn = Database.dataSource().getConnection()) {
            for (String script : Config.list("DB_INIT_SCRIPTS", "")) {
                long start = System.nanoTime();
                int statements = SqlScripts.run(conn, Path.of(script));
                LOG.info(() -> String.format("Ran %s: %d statements in %d ms",
                        script, statements, (System.nanoTime() - start) / 1_000_000));
            }
        } catch (Exception e) {
            // Fail the deployment loudly rather than serve an empty or half-loaded database
            throw new IllegalStateException("Could not run DB_INIT_SCRIPTS: " + scripts, e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Database.close();
    }
}
