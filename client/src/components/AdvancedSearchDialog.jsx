import { useState } from "react";
import { Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, TextField } from "@mui/material";
import { EMPTY_FILTERS } from "../constants";

const FIELDS = [
  { name: "doc_id", label: "Document id", helper: "Starts with", inputMode: "numeric" },
  { name: "invoice_id", label: "Invoice id", helper: "Exact match", inputMode: "numeric" },
  { name: "cust_number", label: "Customer number", helper: "Starts with" },
  { name: "business_year", label: "Business year", helper: "e.g. 2020", inputMode: "numeric" },
];

export default function AdvancedSearchDialog({ filters, open, onClose, onSearch }) {
  const [values, setValues] = useState(filters);

  const submit = (event) => {
    event.preventDefault();
    onSearch(Object.fromEntries(Object.entries(values).map(([key, value]) => [key, value.trim()])));
  };

  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth slotProps={{ paper: { component: "form", onSubmit: submit } }}>
      <DialogTitle>Advanced search</DialogTitle>
      <DialogContent dividers>
        <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" } }}>
          {FIELDS.map((field, index) => (
            <TextField
              key={field.name}
              label={field.label}
              value={values[field.name]}
              onChange={(e) => setValues((v) => ({ ...v, [field.name]: e.target.value }))}
              helperText={field.helper}
              size="small"
              autoFocus={index === 0}
              slotProps={{ htmlInput: field.inputMode ? { inputMode: field.inputMode } : undefined }}
            />
          ))}
        </Box>
      </DialogContent>
      <DialogActions>
        <Button onClick={() => setValues(EMPTY_FILTERS)} sx={{ mr: "auto" }}>
          Clear all
        </Button>
        <Button onClick={onClose}>Cancel</Button>
        <Button type="submit" variant="contained">
          Search
        </Button>
      </DialogActions>
    </Dialog>
  );
}
