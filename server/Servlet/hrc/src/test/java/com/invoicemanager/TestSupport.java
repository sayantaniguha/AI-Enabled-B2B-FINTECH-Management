package com.invoicemanager;

import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Constants;
import org.apache.catalina.startup.ContextConfig;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.apache.tomcat.util.scan.StandardJarScanner;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

final class TestSupport {

    static final Path SCHEMA = Path.of("../../database/schema.sql");

    private TestSupport() {
    }

    /** Runs a .sql file statement by statement (comments stripped, split on ';'). */
    static void runScript(Connection conn, Path script) throws IOException, SQLException {
        String sql = Files.readAllLines(script, StandardCharsets.UTF_8).stream()
                .filter(line -> !line.trim().startsWith("--"))
                .collect(Collectors.joining("\n"));
        try (Statement st = conn.createStatement()) {
            for (String statement : sql.split(";\\s*(\\n|$)")) {
                if (!statement.isBlank()) {
                    st.execute(statement);
                }
            }
        }
    }

    /**
     * Starts the webapp the way Tomcat would deploy hrc.war: web.xml and the
     * @WebServlet / @WebFilter / @WebListener annotations are processed for real.
     */
    static Tomcat startTomcat() throws Exception {
        return startTomcat(0);
    }

    /** @param port 0 picks a free port */
    static Tomcat startTomcat(int port) throws Exception {
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(Files.createTempDirectory("tomcat-test").toString());
        tomcat.setPort(port);
        tomcat.getConnector();

        File docBase = new File("src/main/webapp").getAbsoluteFile();
        Context ctx = tomcat.addContext("/hrc", docBase.getPath());
        ctx.setParentClassLoader(TestSupport.class.getClassLoader());

        ContextConfig config = new ContextConfig();
        config.setDefaultWebXml(Constants.NoDefaultWebXml);
        ctx.addLifecycleListener(config);

        StandardRoot resources = new StandardRoot(ctx);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes",
                new File("target/classes").getAbsolutePath(), "/"));
        ctx.setResources(resources);

        StandardJarScanner scanner = new StandardJarScanner();
        scanner.setScanClassPath(false);
        scanner.setScanManifest(false);
        ctx.setJarScanner(scanner);

        Wrapper staticFiles = Tomcat.addServlet(ctx, "default", "org.apache.catalina.servlets.DefaultServlet");
        staticFiles.setLoadOnStartup(1);
        ctx.addServletMappingDecoded("/", "default");
        ctx.addMimeMapping("html", "text/html");

        tomcat.start();
        return tomcat;
    }
}
