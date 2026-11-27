package com.invoicemanager.servlet;

import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.sql.SQLException;

/**
 * Invoice count per currency, e.g. {"CAD": 3917, "USD": 44922}.
 * The original built this query by pasting `invoice_curr` into the SQL text,
 * which allowed SQL injection; the value is now a bound parameter.
 */
@WebServlet("/api/PieChart")
public class PieChartServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected boolean allowGet() {
        return true;
    }

    @Override
    protected Object handle(Params p) throws SQLException {
        String currency = p.optional("invoice_curr", 3);
        return dao.countByCurrency(currency == null ? null : currency.toUpperCase());
    }
}
