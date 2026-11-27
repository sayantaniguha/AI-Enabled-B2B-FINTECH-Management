package com.invoicemanager.web;

import com.invoicemanager.dao.InvoiceDao;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Base class for the JSON endpoints: parses input, maps errors to HTTP status
 * codes and writes the response. Every error body has the dashboard's
 * {"code": n, "message": "..."} shape.
 */
public abstract class ApiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ApiServlet.class.getName());

    protected transient InvoiceDao dao;

    @Override
    public void init() {
        dao = new InvoiceDao();
    }

    /** Handles the request and returns the object to serialise as JSON. */
    protected abstract Object handle(Params params) throws SQLException;

    /** Read-only endpoints also answer GET; writes are POST-only. */
    protected boolean allowGet() {
        return false;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        respond(req, resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (allowGet()) {
            respond(req, resp);
        } else {
            write(resp, HttpServletResponse.SC_METHOD_NOT_ALLOWED, status(1, "Use POST for this endpoint"));
        }
    }

    private void respond(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            write(resp, HttpServletResponse.SC_OK, handle(new Params(req)));
        } catch (BadRequestException e) {
            write(resp, HttpServletResponse.SC_BAD_REQUEST, status(1, e.getMessage()));
        } catch (SQLIntegrityConstraintViolationException e) {
            write(resp, HttpServletResponse.SC_CONFLICT, status(1, "An invoice with this document id already exists"));
        } catch (SQLException e) {
            // Log the details server-side; don't leak SQL or schema details to the client.
            LOG.log(Level.SEVERE, "Database error in " + req.getRequestURI(), e);
            write(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, status(2, "Database error"));
        }
    }

    private static void write(HttpServletResponse resp, int statusCode, Object body) throws IOException {
        resp.setStatus(statusCode);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(Json.GSON.toJson(body));
    }

    protected static Map<String, Object> status(int code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("message", message);
        return body;
    }

    protected static Map<String, Object> ok(String message) {
        return status(0, message);
    }
}
