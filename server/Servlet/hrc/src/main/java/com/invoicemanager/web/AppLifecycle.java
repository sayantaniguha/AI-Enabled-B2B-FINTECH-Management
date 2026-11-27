package com.invoicemanager.web;

import com.invoicemanager.db.Database;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Closes the connection pool when the app is undeployed or Tomcat stops. */
@WebListener
public class AppLifecycle implements ServletContextListener {

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Database.close();
    }
}
