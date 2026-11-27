import { useState } from "react";
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  TextField,
} from "@mui/material";
import { addInvoice } from "../api";
import { CURRENCIES } from "../constants";

const FIELDS = [
  { name: "business_code", label: "Business code", required: true, helper: "e.g. U001" },
  { name: "cust_number", label: "Customer number", required: true },
  { name: "name_customer", label: "Customer name" },
  { name: "doc_id", label: "Document id", required: true, inputMode: "numeric" },
  { name: "invoice_id", label: "Invoice id", inputMode: "numeric", helper: "Defaults to the document id" },
  { name: "total_open_amount", label: "Open amount", required: true, inputMode: "decimal" },
  { name: "invoice_currency", label: "Currency", required: true, select: CURRENCIES },
  { name: "cust_payment_terms", label: "Payment terms", required: true, helper: "e.g. NAH4" },
  { name: "posting_date", label: "Posting date", required: true, type: "date" },
  { name: "document_create_date", label: "Document create date", type: "date", helper: "Defaults to posting date" },
  { name: "baseline_create_date", label: "Baseline create date", type: "date", helper: "Defaults to create date" },
  { name: "due_in_date", label: "Due date", required: true, type: "date" },
  { name: "clear_date", label: "Clear date", type: "date", helper: "Leave empty if unpaid" },
  { name: "business_year", label: "Business year", inputMode: "numeric", helper: "Defaults to posting year" },
  { name: "document_type", label: "Document type", helper: "Defaults to RV" },
  { name: "posting_id", label: "Posting id", inputMode: "numeric" },
];

const EMPTY = Object.fromEntries(FIELDS.map((f) => [f.name, f.name === "invoice_currency" ? "USD" : ""]));

function validate(values) {
  const errors = {};
  for (const field of FIELDS) {
    if (field.required && !values[field.name].trim()) errors[field.name] = "Required";
  }
  const amount = values.total_open_amount.trim();
  if (amount && (Number.isNaN(Number(amount)) || Number(amount) < 0)) {
    errors.total_open_amount = "Enter a positive number";
  }
  if (values.posting_date && values.due_in_date && values.due_in_date < values.posting_date) {
    errors.due_in_date = "Due date can't be before the posting date";
  }
  return errors;
}

export default function AddInvoiceDialog({ open, onClose, onSaved }) {
  const [values, setValues] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [serverError, setServerError] = useState(null);
  const [saving, setSaving] = useState(false);

  const change = (event) => {
    const { name, value } = event.target;
    setValues((v) => ({ ...v, [name]: value }));
    setErrors((e) => ({ ...e, [name]: undefined }));
  };

  const submit = async (event) => {
    event.preventDefault();
    const found = validate(values);
    setErrors(found);
    if (Object.keys(found).length > 0) return;

    setSaving(true);
    setServerError(null);
    try {
      const result = await addInvoice({ ...values, document_create_date1: values.document_create_date });
      onSaved(`Invoice ${values.doc_id} added (Sl no ${result.sl_no})`);
    } catch (error) {
      setServerError(error.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog open={open} onClose={onClose} maxWidth="md" fullWidth slotProps={{ paper: { component: "form", onSubmit: submit, noValidate: true } }}>
      <DialogTitle>Add invoice</DialogTitle>
      <DialogContent dividers>
        {serverError && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {serverError}
          </Alert>
        )}
        <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr", md: "1fr 1fr 1fr" } }}>
          {FIELDS.map((field) => (
            <TextField
              key={field.name}
              name={field.name}
              label={field.label}
              value={values[field.name]}
              onChange={change}
              required={field.required}
              type={field.type || "text"}
              select={Boolean(field.select)}
              error={Boolean(errors[field.name])}
              helperText={errors[field.name] || field.helper || " "}
              size="small"
              slotProps={{
                inputLabel: field.type === "date" ? { shrink: true } : undefined,
                htmlInput: field.inputMode ? { inputMode: field.inputMode } : undefined,
              }}
            >
              {field.select?.map((option) => (
                <MenuItem key={option} value={option}>
                  {option}
                </MenuItem>
              ))}
            </TextField>
          ))}
        </Box>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button type="submit" variant="contained" loading={saving}>
          Add invoice
        </Button>
      </DialogActions>
    </Dialog>
  );
}
