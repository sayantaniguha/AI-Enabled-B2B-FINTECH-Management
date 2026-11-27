package com.invoicemanager.servlet;

import com.invoicemanager.web.ApiServlet;
import com.invoicemanager.web.BadRequestException;
import com.invoicemanager.web.Params;
import jakarta.servlet.annotation.WebServlet;

import java.sql.SQLException;

/** Stores the ML API's predicted payment date and aging bucket for an invoice. */
@WebServlet("/api/Predict")
public class PredictServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected Object handle(Params p) throws SQLException {
        int slNo = p.requiredInt("sl_no");
        if (dao.savePrediction(slNo, p.optional("aging_bucket", 20), p.optionalDate("predicted")) == 0) {
            throw new BadRequestException("No invoice with sl_no " + slNo);
        }
        return ok("Prediction saved");
    }
}
