import { formatAmount, formatDate, formatValue } from "../format";

/** Grid columns. Every id is a sortable column on the servlet API. */
export const COLUMNS = [
  { id: "sl_no", label: "Sl no", align: "right" },
  { id: "business_code", label: "Business code" },
  { id: "cust_number", label: "Customer no." },
  { id: "name_customer", label: "Customer name" },
  { id: "clear_date", label: "Clear date", format: formatDate },
  { id: "business_year", label: "Business year" },
  { id: "doc_id", label: "Document id" },
  { id: "posting_date", label: "Posting date", format: formatDate },
  { id: "document_create_date", label: "Document create date", format: formatDate },
  { id: "due_in_date", label: "Due date", format: formatDate },
  { id: "invoice_currency", label: "Currency" },
  { id: "document_type", label: "Document type" },
  { id: "posting_id", label: "Posting id" },
  { id: "total_open_amount", label: "Open amount", align: "right", format: formatAmount },
  { id: "baseline_create_date", label: "Baseline create date", format: formatDate },
  { id: "cust_payment_terms", label: "Payment terms" },
  { id: "invoice_id", label: "Invoice id" },
  { id: "predicted", label: "Predicted payment date" },
  { id: "aging_bucket", label: "Aging bucket" },
].map((column) => ({ format: formatValue, align: "left", ...column }));
