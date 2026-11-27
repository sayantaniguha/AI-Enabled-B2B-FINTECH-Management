package com.invoicemanager.servlet;

import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.BadRequestException;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.sql.SQLException;

/** Edits an invoice's currency and payment terms. */
@WebServlet("/api/update")
public class UpdateServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected Object handle(Params p) throws SQLException {
        int slNo = p.requiredInt("sl_no");
        String currency = AddServlet.currency(p.required("invoice_currency", 3));
        String terms = p.required("cust_payment_terms", 10);

        if (dao.updateTerms(slNo, currency, terms) == 0) {
            throw new BadRequestException("No invoice with sl_no " + slNo);
        }
        return ok("Invoice updated");
    }
}
