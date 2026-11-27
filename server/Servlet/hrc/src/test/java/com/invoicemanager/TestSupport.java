package com.invoicemanager;

import com.invoicemanager.db.SqlScripts;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;

final class TestSupport {

    static final Path SCHEMA = Path.of("../../database/schema.sql");

    private TestSupport() {
    }

    /** Runs a .sql file with the same runner the app uses for DB_INIT_SCRIPTS. */
    static void runScript(Connection conn, Path script) throws IOException, SQLException {
        SqlScripts.run(conn, script);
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
