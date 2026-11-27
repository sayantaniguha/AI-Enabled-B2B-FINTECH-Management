package com.invoicemanager.dao;

import com.invoicemanager.db.Database;
import com.invoicemanager.model.Invoice;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * All SQL for the invoice table. Every value is bound as a parameter, and
 * every connection, statement and result set is closed with try-with-resources.
 */
public class InvoiceDao {

    /** Filters for the invoice grid. Null fields are ignored. */
    public record Search(String docId, String custNumber, Long invoiceId, Integer businessYear) {
    }

    /** Inclusive date ranges for the analytics view. Null bounds are ignored. */
    public record DateRanges(LocalDate clearFrom, LocalDate clearTo,
                             LocalDate dueFrom, LocalDate dueTo,
                             LocalDate baselineFrom, LocalDate baselineTo) {
    }

    /** Columns the grid may sort by. Anything else is rejected, so ORDER BY can't be injected. */
    public static final Set<String> SORTABLE_COLUMNS = Set.of(
            "sl_no", "business_code", "cust_number", "name_customer", "clear_date", "business_year",
            "doc_id", "posting_date", "document_create_date", "due_in_date", "invoice_currency",
            "document_type", "posting_id", "total_open_amount", "baseline_create_date",
            "cust_payment_terms", "invoice_id", "aging_bucket", "predicted");

    private static final String COLUMNS = "sl_no, business_code, cust_number, name_customer, clear_date, "
            + "business_year, doc_id, posting_date, document_create_date, document_create_date1, due_in_date, "
            + "invoice_currency, document_type, posting_id, area_business, total_open_amount, "
            + "baseline_create_date, cust_payment_terms, invoice_id, isOpen, aging_bucket, predicted, is_deleted";

    private final DataSource dataSource;

    public InvoiceDao() {
        this(Database.dataSource());
    }

    public InvoiceDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<Invoice> search(Search search, String orderBy, boolean descending, int offset, int limit)
            throws SQLException {
        if (!SORTABLE_COLUMNS.contains(orderBy)) {
            throw new IllegalArgumentException("Unsupported sort column: " + orderBy);
        }
        List<Object> args = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM invoice" + where(search, args)
                + " ORDER BY " + orderBy + (descending ? " DESC" : " ASC") + ", sl_no"
                + " LIMIT ? OFFSET ?";
        args.add(limit);
        args.add(offset);

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = prepare(conn, sql, args);
             ResultSet rs = ps.executeQuery()) {
            List<Invoice> invoices = new ArrayList<>();
            while (rs.next()) {
                invoices.add(map(rs));
            }
            return invoices;
        }
    }

    public long count(Search search) throws SQLException {
        List<Object> args = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM invoice" + where(search, args);
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = prepare(conn, sql, args);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    /** Inserts an invoice and returns its generated sl_no. */
    public int add(Invoice inv) throws SQLException {
        String sql = "INSERT INTO invoice (business_code, cust_number, name_customer, clear_date, business_year, "
                + "doc_id, posting_date, document_create_date, document_create_date1, due_in_date, invoice_currency, "
                + "document_type, posting_id, area_business, total_open_amount, baseline_create_date, "
                + "cust_payment_terms, invoice_id, isOpen, aging_bucket, predicted, is_deleted) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            int i = 1;
            setString(ps, i++, inv.businessCode());
            setString(ps, i++, inv.custNumber());
            setString(ps, i++, inv.nameCustomer());
            setDate(ps, i++, inv.clearDate());
            setInt(ps, i++, inv.businessYear());
            setString(ps, i++, inv.docId());
            setDate(ps, i++, inv.postingDate());
            setDate(ps, i++, inv.documentCreateDate());
            setDate(ps, i++, inv.documentCreateDate1());
            setDate(ps, i++, inv.dueInDate());
            setString(ps, i++, inv.invoiceCurrency());
            setString(ps, i++, inv.documentType());
            setInt(ps, i++, inv.postingId());
            setString(ps, i++, inv.areaBusiness());
            ps.setBigDecimal(i++, inv.totalOpenAmount());
            setDate(ps, i++, inv.baselineCreateDate());
            setString(ps, i++, inv.custPaymentTerms());
            if (inv.invoiceId() == null) ps.setNull(i++, Types.BIGINT); else ps.setLong(i++, inv.invoiceId());
            ps.setInt(i++, inv.isOpen());
            setString(ps, i++, inv.agingBucket());
            setDate(ps, i, inv.predicted() == null ? null : LocalDate.parse(inv.predicted()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public int updateTerms(int slNo, String currency, String paymentTerms) throws SQLException {
        return update("UPDATE invoice SET invoice_currency = ?, cust_payment_terms = ? WHERE sl_no = ? AND is_deleted = 0",
                currency, paymentTerms, slNo);
    }

    public int savePrediction(int slNo, String agingBucket, LocalDate predicted) throws SQLException {
        return update("UPDATE invoice SET aging_bucket = ?, predicted = ? WHERE sl_no = ? AND is_deleted = 0",
                agingBucket, predicted, slNo);
    }

    /** Soft delete: rows stay in the table with is_deleted = 1. */
    public int softDelete(List<Integer> slNos) throws SQLException {
        if (slNos.isEmpty()) {
            return 0;
        }
        String placeholders = String.join(", ", Collections.nCopies(slNos.size(), "?"));
        return update("UPDATE invoice SET is_deleted = 1 WHERE is_deleted = 0 AND sl_no IN (" + placeholders + ")",
                slNos.toArray());
    }

    /** Invoice count per currency, or for one currency when {@code currency} is given. */
    public Map<String, Long> countByCurrency(String currency) throws SQLException {
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT invoice_currency, COUNT(*) FROM invoice WHERE is_deleted = 0");
        if (currency != null) {
            sql.append(" AND invoice_currency = ?");
            args.add(currency);
        }
        sql.append(" GROUP BY invoice_currency ORDER BY invoice_currency");
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = prepare(conn, sql.toString(), args);
             ResultSet rs = ps.executeQuery()) {
            Map<String, Long> counts = new LinkedHashMap<>();
            while (rs.next()) {
                counts.put(rs.getString(1), rs.getLong(2));
            }
            return counts;
        }
    }

    /** Customers and open amount per business code, within the given date ranges. */
    public List<Map<String, Object>> summaryByBusiness(DateRanges ranges) throws SQLException {
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT business_code, COUNT(DISTINCT cust_number), SUM(total_open_amount) FROM invoice WHERE is_deleted = 0");
        between(sql, args, "clear_date", ranges.clearFrom(), ranges.clearTo());
        between(sql, args, "due_in_date", ranges.dueFrom(), ranges.dueTo());
        between(sql, args, "baseline_create_date", ranges.baselineFrom(), ranges.baselineTo());
        sql.append(" GROUP BY business_code ORDER BY business_code");

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = prepare(conn, sql.toString(), args);
             ResultSet rs = ps.executeQuery()) {
            List<Map<String, Object>> rows = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("business_code", rs.getString(1));
                row.put("no_of_cust", rs.getInt(2));
                row.put("total_open_amount", rs.getBigDecimal(3));
                rows.add(row);
            }
            return rows;
        }
    }

    public boolean ping() {
        try (Connection conn = dataSource.getConnection()) {
            return conn.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    // ---- helpers -------------------------------------------------------------------------------

    private static String where(Search s, List<Object> args) {
        StringBuilder sql = new StringBuilder(" WHERE is_deleted = 0");
        if (s.docId() != null) {
            sql.append(" AND doc_id LIKE ?");
            args.add(prefix(s.docId()));
        }
        if (s.custNumber() != null) {
            sql.append(" AND cust_number LIKE ?");
            args.add(prefix(s.custNumber()));
        }
        if (s.invoiceId() != null) {
            sql.append(" AND invoice_id = ?");
            args.add(s.invoiceId());
        }
        if (s.businessYear() != null) {
            sql.append(" AND business_year = ?");
            args.add(s.businessYear());
        }
        return sql.toString();
    }

    /** "starts with" pattern, with LIKE wildcards in the user's text escaped. */
    private static String prefix(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private static void between(StringBuilder sql, List<Object> args, String column, LocalDate from, LocalDate to) {
        if (from != null) {
            sql.append(" AND ").append(column).append(" >= ?");
            args.add(from);
        }
        if (to != null) {
            sql.append(" AND ").append(column).append(" <= ?");
            args.add(to);
        }
    }

    private int update(String sql, Object... args) throws SQLException {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = prepare(conn, sql, Arrays.asList(args))) {
            return ps.executeUpdate();
        }
    }

    private static PreparedStatement prepare(Connection conn, String sql, List<Object> args) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(sql);
        try {
            for (int i = 0; i < args.size(); i++) {
                ps.setObject(i + 1, args.get(i));
            }
            return ps;
        } catch (SQLException e) {
            ps.close();
            throw e;
        }
    }

    private static void setString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) ps.setNull(index, Types.VARCHAR); else ps.setString(index, value);
    }

    private static void setInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) ps.setNull(index, Types.INTEGER); else ps.setInt(index, value);
    }

    private static void setDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) ps.setNull(index, Types.DATE); else ps.setObject(index, value);
    }

    private static Invoice map(ResultSet rs) throws SQLException {
        return new Invoice(
                rs.getInt("sl_no"),
                rs.getString("business_code"),
                rs.getString("cust_number"),
                rs.getString("name_customer"),
                rs.getObject("clear_date", LocalDate.class),
                rs.getObject("business_year", Integer.class),
                rs.getString("doc_id"),
                rs.getObject("posting_date", LocalDate.class),
                rs.getObject("document_create_date", LocalDate.class),
                rs.getObject("document_create_date1", LocalDate.class),
                rs.getObject("due_in_date", LocalDate.class),
                rs.getString("invoice_currency"),
                rs.getString("document_type"),
                rs.getObject("posting_id", Integer.class),
                rs.getString("area_business"),
                rs.getBigDecimal("total_open_amount"),
                rs.getObject("baseline_create_date", LocalDate.class),
                rs.getString("cust_payment_terms"),
                rs.getObject("invoice_id", Long.class),
                rs.getInt("isOpen"),
                rs.getString("aging_bucket"),
                toText(rs.getObject("predicted", LocalDate.class)),
                rs.getInt("is_deleted"));
    }

    private static String toText(LocalDate date) {
        return date == null ? null : date.toString();
    }
}
