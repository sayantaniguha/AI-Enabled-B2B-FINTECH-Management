package com.invoicemanager.servlet;

import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.sql.SQLException;

/** Total number of (non-deleted) invoices matching the same filters as /api/load. Returns a bare number. */
@WebServlet("/api/CountServlet")
public class CountServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected boolean allowGet() {
        return true;
    }

    @Override
    protected Object handle(Params p) throws SQLException {
        return dao.count(LoadServlet.searchFrom(p));
    }
}
