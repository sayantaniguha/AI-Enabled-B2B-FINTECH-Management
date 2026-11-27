import { useCallback, useEffect, useState } from "react";
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  LinearProgress,
  MenuItem,
  TextField,
  Typography,
} from "@mui/material";
import { businessSummary, currencyCounts } from "../api";
import { formatCompact, formatCount } from "../format";
import BarList from "./BarList";
import { CURRENCIES } from "../constants";

const RANGES = [
  { label: "Clear date", from: "from_cl", to: "to_cl" },
  { label: "Due date", from: "from_due", to: "to_due" },
  { label: "Baseline create date", from: "from_base", to: "to_base" },
];

const NO_FILTERS = { from_cl: "", to_cl: "", from_due: "", to_due: "", from_base: "", to_base: "", currency: "" };

const byValueDesc = (a, b) => b.value - a.value;

export default function AnalyticsDialog({ open, onClose }) {
  const [filters, setFilters] = useState(NO_FILTERS);
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const load = useCallback(async (applied) => {
    setLoading(true);
    setError(null);
    try {
      const { currency, ...ranges } = applied;
      const [businesses, currencies] = await Promise.all([businessSummary(ranges), currencyCounts(currency)]);
      setResult({ businesses, currencies });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load(NO_FILTERS);
  }, [load]);

  const set = (name) => (event) => setFilters((f) => ({ ...f, [name]: event.target.value }));

  const businesses = result?.businesses ?? [];
  const amountItems = businesses
    .map((b) => ({ label: b.business_code, value: b.total_open_amount ?? 0, display: formatCompact(b.total_open_amount ?? 0) }))
    .sort(byValueDesc);
  const customerItems = businesses
    .map((b) => ({ label: b.business_code, value: b.no_of_cust, display: formatCount(b.no_of_cust) }))
    .sort(byValueDesc);
  const currencyEntries = Object.entries(result?.currencies ?? {});
  const invoiceTotal = currencyEntries.reduce((sum, [, n]) => sum + n, 0);
  const currencyItems = currencyEntries
    .map(([code, n]) => ({
      label: code,
      value: n,
      display: `${formatCount(n)} (${invoiceTotal ? Math.round((n / invoiceTotal) * 100) : 0}%)`,
    }))
    .sort(byValueDesc);

  return (
    <Dialog open={open} onClose={onClose} maxWidth="md" fullWidth>
      <DialogTitle>Analytics</DialogTitle>
      <DialogContent dividers>
        <Box
          component="form"
          onSubmit={(event) => {
            event.preventDefault();
            load(filters);
          }}
          sx={{ display: "grid", gap: 1.5, gridTemplateColumns: { xs: "1fr 1fr", md: "repeat(3, 1fr)" }, mb: 2 }}
        >
          {RANGES.map((range) => (
            <Box key={range.label} sx={{ display: "contents" }}>
              <TextField
                type="date"
                size="small"
                label={`${range.label} from`}
                value={filters[range.from]}
                onChange={set(range.from)}
                slotProps={{ inputLabel: { shrink: true } }}
              />
              <TextField
                type="date"
                size="small"
                label={`${range.label} to`}
                value={filters[range.to]}
                onChange={set(range.to)}
                slotProps={{ inputLabel: { shrink: true } }}
              />
            </Box>
          ))}
          <TextField select size="small" label="Currency (invoice count)" value={filters.currency} onChange={set("currency")}>
            <MenuItem value="">All currencies</MenuItem>
            {CURRENCIES.map((c) => (
              <MenuItem key={c} value={c}>
                {c}
              </MenuItem>
            ))}
          </TextField>
          <Box sx={{ display: "flex", gap: 1, alignItems: "center", gridColumn: { md: "span 2" } }}>
            <Button type="submit" variant="contained">
              Apply
            </Button>
            <Button
              onClick={() => {
                setFilters(NO_FILTERS);
                load(NO_FILTERS);
              }}
            >
              Reset
            </Button>
          </Box>
        </Box>

        <Box sx={{ height: 4, mb: 1 }}>{loading && <LinearProgress aria-label="Loading analytics" />}</Box>
        {error && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {error}
          </Alert>
        )}
        {result && (
          <Box sx={{ display: "grid", gap: 3, gridTemplateColumns: { xs: "1fr", md: "1fr 1fr" } }}>
            <BarList title="Total open amount by business code" items={amountItems} />
            <BarList title="Customers by business code" items={customerItems} />
            <BarList title="Invoices by currency" items={currencyItems} />
            <Typography variant="caption" color="text.secondary" sx={{ alignSelf: "end" }}>
              Date ranges apply to the business-code charts; the currency filter applies to the invoice count.
              Deleted invoices are excluded.
            </Typography>
          </Box>
        )}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  );
}
