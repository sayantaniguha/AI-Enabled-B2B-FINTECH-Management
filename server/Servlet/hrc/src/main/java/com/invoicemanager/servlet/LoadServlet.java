package com.invoicemanager.servlet;

import com.invoicemanager.dao.InvoiceDao;
import com.invoicemanager.model.Invoice;
import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.BadRequestException;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** One page of invoices for the grid, with optional search filters and sorting. */
@WebServlet("/api/load")
public class LoadServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected boolean allowGet() {
        return true;
    }

    @Override
    protected Object handle(Params p) throws SQLException {
        int offset = p.intOrDefault("offset", 0, 0, Integer.MAX_VALUE);
        int limit = p.intOrDefault("limit", 100, 1, 500);
        String orderBy = p.optional("order_by_column", 40);
        if (orderBy == null) {
            orderBy = "sl_no";
        }
        if (!InvoiceDao.SORTABLE_COLUMNS.contains(orderBy)) {
            throw new BadRequestException("Cannot sort by `" + orderBy + "`");
        }

        List<Invoice> rows = dao.search(searchFrom(p), orderBy, p.flag("sort_desc"), offset, limit);

        Map<String, Object> body = ok("Success");
        body.put("count", rows.size());
        body.put("data", rows);
        return body;
    }

    static InvoiceDao.Search searchFrom(Params p) {
        Integer year;
        String rawYear = p.optionalAny(10, "business_year", "buisness_year"); // older clients misspell it
        try {
            year = rawYear == null ? null : Integer.valueOf(rawYear);
        } catch (NumberFormatException e) {
            throw new BadRequestException("`business_year` must be a year such as 2020");
        }
        return new InvoiceDao.Search(
                p.optional("doc_id", 20),
                p.optional("cust_number", 20),
                p.optionalLong("invoice_id"),
                year);
    }
}
