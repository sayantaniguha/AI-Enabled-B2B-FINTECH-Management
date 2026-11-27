package com.invoicemanager.servlet;

import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.BadRequestException;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Soft-deletes one or more invoices by sl_no. */
@WebServlet("/api/delete")
public class DeleteServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected Object handle(Params p) throws SQLException {
        List<Integer> slNos = p.intList("sl_no", 1000);
        if (slNos.isEmpty()) {
            throw new BadRequestException("`sl_no` is required");
        }
        int deleted = dao.softDelete(slNos);
        Map<String, Object> body = ok(deleted + " invoice(s) deleted");
        body.put("deleted", deleted);
        return body;
    }
}
