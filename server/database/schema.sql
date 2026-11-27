-- Invoice table for the dashboard (MySQL 8+).
--
-- Usage:
--   mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS b2b_invoices CHARACTER SET utf8mb4"
--   mysql -u root -p b2b_invoices < schema.sql
--   python build_seed.py "../../ML Model/dataset.csv" seed.sql
--   mysql -u root -p b2b_invoices < seed.sql
--
-- Warning: this drops and recreates the table.

DROP TABLE IF EXISTS invoice;

CREATE TABLE invoice (
    sl_no                 INT            AUTO_INCREMENT PRIMARY KEY,
    business_code         VARCHAR(10)    NOT NULL,
    cust_number           VARCHAR(20)    NOT NULL,
    name_customer         VARCHAR(100),
    clear_date            DATE,
    business_year         SMALLINT,
    doc_id                VARCHAR(20)    NOT NULL,
    posting_date          DATE           NOT NULL,
    document_create_date  DATE,
    document_create_date1 DATE,
    due_in_date           DATE           NOT NULL,
    invoice_currency      CHAR(3)        NOT NULL,
    document_type         VARCHAR(5),
    posting_id            INT,
    area_business         VARCHAR(10),
    total_open_amount     DECIMAL(15, 2) NOT NULL,
    baseline_create_date  DATE,
    cust_payment_terms    VARCHAR(10)    NOT NULL,
    invoice_id            BIGINT,
    isOpen                TINYINT        DEFAULT 0 NOT NULL,
    aging_bucket          VARCHAR(20),
    predicted             DATE,
    is_deleted            TINYINT        DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uq_invoice_doc_id ON invoice (doc_id);
CREATE INDEX idx_invoice_cust_number ON invoice (cust_number);
CREATE INDEX idx_invoice_business_code ON invoice (business_code);
