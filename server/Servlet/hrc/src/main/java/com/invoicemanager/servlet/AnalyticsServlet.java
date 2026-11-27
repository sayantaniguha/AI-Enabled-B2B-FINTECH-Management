package com.invoicemanager.servlet;

import com.invoicemanager.dao.InvoiceDao;
import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.sql.SQLException;

/**
 * Customers and total open amount per business code for the analytics view.
 * Every date range is optional. (The original always filtered on clear_date,
 * which silently dropped every unpaid invoice from the totals.)
 */
@WebServlet({"/Combined", "/api/analytics"})
public class AnalyticsServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected boolean allowGet() {
        return true;
    }

    @Override
    protected Object handle(Params p) throws SQLException {
        return dao.summaryByBusiness(new InvoiceDao.DateRanges(
                p.optionalDate("from_cl"), p.optionalDate("to_cl"),
                p.optionalDate("from_due"), p.optionalDate("to_due"),
                p.optionalDate("from_base"), p.optionalDate("to_base")));
    }
}
