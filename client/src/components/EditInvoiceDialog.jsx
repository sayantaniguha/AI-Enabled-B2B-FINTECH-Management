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
  Typography,
} from "@mui/material";
import { updateInvoice } from "../api";
import { CURRENCIES } from "../constants";

/** Edits currency and payment terms of one invoice. Mount it fresh per invoice. */
export default function EditInvoiceDialog({ invoice, open, onClose, onSaved }) {
  const [currency, setCurrency] = useState(invoice.invoice_currency || "USD");
  const [terms, setTerms] = useState(invoice.cust_payment_terms || "");
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  const submit = async (event) => {
    event.preventDefault();
    if (!terms.trim()) {
      setError("Payment terms are required");
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await updateInvoice(invoice.sl_no, { invoice_currency: currency, cust_payment_terms: terms });
      onSaved(`Invoice ${invoice.doc_id} updated`);
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const options = CURRENCIES.includes(currency) ? CURRENCIES : [currency, ...CURRENCIES];

  return (
    <Dialog open={open} onClose={onClose} maxWidth="xs" fullWidth slotProps={{ paper: { component: "form", onSubmit: submit, noValidate: true } }}>
      <DialogTitle>Edit invoice</DialogTitle>
      <DialogContent dividers>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          Document {invoice.doc_id} · {invoice.name_customer || invoice.cust_number}
        </Typography>
        {error && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {error}
          </Alert>
        )}
        <Box sx={{ display: "grid", gap: 2 }}>
          <TextField select label="Currency" value={currency} onChange={(e) => setCurrency(e.target.value)} size="small">
            {options.map((option) => (
              <MenuItem key={option} value={option}>
                {option}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            label="Payment terms"
            value={terms}
            onChange={(e) => setTerms(e.target.value)}
            required
            size="small"
            autoFocus
          />
        </Box>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button type="submit" variant="contained" loading={saving}>
          Save
        </Button>
      </DialogActions>
    </Dialog>
  );
}
