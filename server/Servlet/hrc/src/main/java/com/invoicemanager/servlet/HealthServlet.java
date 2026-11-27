package com.invoicemanager.servlet;

import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.util.LinkedHashMap;
import java.util.Map;

/** Liveness check: reports whether the database is reachable. */
@WebServlet("/api/health")
public class HealthServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected boolean allowGet() {
        return true;
    }

    @Override
    protected Object handle(Params p) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "ok");
        body.put("database", dao.ping() ? "up" : "down");
        return body;
    }
}
