package com.invoicemanager.servlet;

import com.invoicemanager.model.Invoice;
import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.BadRequestException;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

/** Creates an invoice from the dashboard's "Add" form. */
@WebServlet("/api/add")
public class AddServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected Object handle(Params p) throws SQLException {
        String docId = p.required("doc_id", 20);
        LocalDate postingDate = p.requiredDate("posting_date");
        LocalDate dueDate = p.requiredDate("due_in_date");
        LocalDate clearDate = p.optionalDate("clear_date");

        LocalDate created = orDefault(p.optionalDate("document_create_date"), postingDate);
        LocalDate created1 = orDefault(p.optionalDate("document_create_date1"), created);
        LocalDate baseline = orDefault(p.optionalDate("baseline_create_date"), created);
        if (dueDate.isBefore(baseline)) {
            throw new BadRequestException("`due_in_date` can't be before the invoice was created");
        }

        BigDecimal amount = p.requiredDecimal("total_open_amount");
        if (amount.signum() < 0) {
            throw new BadRequestException("`total_open_amount` can't be negative");
        }

        String currency = currency(p.required("invoice_currency", 3));
        Integer year = p.optionalInt("business_year");
        Integer postingId = p.optionalInt("posting_id");
        Long invoiceId = p.optionalLong("invoice_id");
        if (invoiceId == null && docId.chars().allMatch(Character::isDigit) && docId.length() <= 18) {
            invoiceId = Long.valueOf(docId);
        }
        String docType = p.optional("document_type", 5);

        Invoice invoice = new Invoice(
                0,
                p.required("business_code", 10),
                p.required("cust_number", 20),
                p.optional("name_customer", 100),
                clearDate,
                year != null ? year : postingDate.getYear(),
                docId,
                postingDate,
                created,
                created1,
                dueDate,
                currency,
                docType != null ? docType : "RV",
                postingId != null ? postingId : 1,
                p.optional("area_business", 10),
                amount,
                baseline,
                p.required("cust_payment_terms", 10),
                invoiceId,
                clearDate == null ? 1 : 0,
                null,
                null,
                0);

        int slNo = dao.add(invoice);
        Map<String, Object> body = ok("Invoice added");
        body.put("sl_no", slNo);
        return body;
    }

    static String currency(String value) {
        String upper = value.toUpperCase();
        if (!upper.matches("[A-Z]{3}")) {
            throw new BadRequestException("`invoice_currency` must be a 3-letter code such as USD");
        }
        return upper;
    }

    private static LocalDate orDefault(LocalDate value, LocalDate fallback) {
        return value != null ? value : fallback;
    }
}
