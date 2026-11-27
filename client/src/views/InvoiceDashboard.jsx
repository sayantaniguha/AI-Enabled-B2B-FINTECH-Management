import { useCallback, useEffect, useState } from "react";
import {
  Alert,
  Badge,
  Box,
  Button,
  Chip,
  IconButton,
  InputAdornment,
  Paper,
  Stack,
  TextField,
  Tooltip,
} from "@mui/material";
import AddIcon from "@mui/icons-material/Add";
import AutoGraphIcon from "@mui/icons-material/AutoGraph";
import BarChartIcon from "@mui/icons-material/BarChart";
import DeleteOutlineIcon from "@mui/icons-material/DeleteOutline";
import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import RefreshIcon from "@mui/icons-material/Refresh";
import SearchIcon from "@mui/icons-material/Search";
import TuneIcon from "@mui/icons-material/Tune";
import { countInvoices, loadInvoices, predictPaymentDates, savePrediction } from "../api";
import { useNotify } from "../components/useNotify";
import InvoiceTable from "../components/InvoiceTable";
import { EMPTY_FILTERS, PAGE_SIZES } from "../constants";
import AddInvoiceDialog from "../components/AddInvoiceDialog";
import EditInvoiceDialog from "../components/EditInvoiceDialog";
import DeleteInvoicesDialog from "../components/DeleteInvoicesDialog";
import AdvancedSearchDialog from "../components/AdvancedSearchDialog";
import AnalyticsDialog from "../components/AnalyticsDialog";

const INITIAL_QUERY = { page: 0, pageSize: PAGE_SIZES[0], orderBy: "sl_no", desc: false, filters: EMPTY_FILTERS };

// After this long, explain that a sleeping server may be starting up
export const SLOW_LOAD_MS = 4000;

const FILTER_LABELS = {
  doc_id: "Document id",
  invoice_id: "Invoice id",
  cust_number: "Customer",
  business_year: "Year",
};

export default function InvoiceDashboard() {
  const notify = useNotify();
  const [query, setQuery] = useState(INITIAL_QUERY);
  const [reloadKey, setReloadKey] = useState(0);
  const [data, setData] = useState({ rows: [], total: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [selected, setSelected] = useState([]);
  const [customerInput, setCustomerInput] = useState("");
  const [dialog, setDialog] = useState(null);
  const [predicting, setPredicting] = useState(false);
  const [slow, setSlow] = useState(false);

  // Free hosting puts idle servers to sleep, and waking one takes about a minute.
  // If loading drags on, say so instead of leaving visitors guessing.
  useEffect(() => {
    if (!loading) {
      setSlow(false);
      return undefined;
    }
    const timer = setTimeout(() => setSlow(true), SLOW_LOAD_MS);
    return () => clearTimeout(timer);
  }, [loading]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  const updateQuery = useCallback((changes) => setQuery((q) => ({ ...q, ...changes })), []);

  // Single place that fetches: runs whenever the query changes or a reload is requested.
  // Each run cancels the previous one, so a slow response can't overwrite a newer one.
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    Promise.all([loadInvoices(query, controller.signal), countInvoices(query.filters, controller.signal)])
      .then(([rows, total]) => {
        setData({ rows, total });
        setError(null);
        setLoading(false);
      })
      .catch((err) => {
        if (err.name === "AbortError") return;
        setError(err.message);
        setLoading(false);
      });
    setSelected([]);
    return () => controller.abort();
  }, [query, reloadKey]);

  // Debounced customer search box.
  useEffect(() => {
    const timer = setTimeout(() => {
      const value = customerInput.trim();
      setQuery((q) =>
        q.filters.cust_number === value ? q : { ...q, page: 0, filters: { ...q.filters, cust_number: value } },
      );
    }, 350);
    return () => clearTimeout(timer);
  }, [customerInput]);

  const applyFilters = (filters) => {
    setCustomerInput(filters.cust_number);
    setQuery((q) => ({ ...q, page: 0, filters }));
  };

  const resetAll = () => {
    setCustomerInput("");
    setQuery(INITIAL_QUERY);
    reload();
  };

  const closeDialog = () => setDialog(null);

  const handleSaved = (message) => {
    setDialog(null);
    notify(message, "success");
    reload();
  };

  const handlePredict = async () => {
    const invoices = data.rows.filter((row) => selected.includes(row.sl_no));
    if (invoices.length === 0) return;
    setPredicting(true);
    try {
      const predictions = await predictPaymentDates(invoices);
      await Promise.all(
        predictions.map((p) => savePrediction(p.sl_no, p.aging_bucket, p.predicted_payment_date)),
      );
      notify(`Predicted payment dates for ${predictions.length} invoice${predictions.length === 1 ? "" : "s"}`, "success");
      reload();
    } catch (err) {
      notify(`Prediction failed: ${err.message}`, "error");
    } finally {
      setPredicting(false);
    }
  };

  const selectedRows = data.rows.filter((row) => selected.includes(row.sl_no));
  const editTarget = selectedRows.length === 1 ? selectedRows[0] : null;
  const activeFilters = Object.entries(query.filters).filter(([, value]) => value);

  return (
    <Paper variant="outlined" sx={{ p: { xs: 1.5, md: 2 } }}>
      <Stack direction={{ xs: "column", lg: "row" }} spacing={1.5} sx={{ mb: 1.5 }} useFlexGap>
        <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: "wrap" }}>
          <Tooltip title={selected.length ? "" : "Select invoices to predict their payment dates"}>
            <span>
              <Button
                variant="contained"
                startIcon={<AutoGraphIcon />}
                onClick={handlePredict}
                disabled={selected.length === 0}
                loading={predicting}
              >
                Predict{selected.length ? ` (${selected.length})` : ""}
              </Button>
            </span>
          </Tooltip>
          <Button variant="outlined" startIcon={<BarChartIcon />} onClick={() => setDialog("analytics")}>
            Analytics
          </Button>
          <Badge badgeContent={activeFilters.length} color="primary">
            <Button variant="outlined" startIcon={<TuneIcon />} onClick={() => setDialog("search")}>
              Advanced search
            </Button>
          </Badge>
        </Stack>

        <Stack direction="row" spacing={1} sx={{ flex: 1, alignItems: "center" }}>
          <Tooltip title="Clear filters and reload">
            <IconButton onClick={resetAll} aria-label="Clear filters and reload">
              <RefreshIcon />
            </IconButton>
          </Tooltip>
          <TextField
            size="small"
            placeholder="Search customer number"
            value={customerInput}
            onChange={(e) => setCustomerInput(e.target.value)}
            sx={{ flex: 1, maxWidth: 320 }}
            slotProps={{
              htmlInput: { "aria-label": "Search customer number" },
              input: {
                startAdornment: (
                  <InputAdornment position="start">
                    <SearchIcon fontSize="small" />
                  </InputAdornment>
                ),
              },
            }}
          />
        </Stack>

        <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: "wrap" }}>
          <Button variant="outlined" startIcon={<AddIcon />} onClick={() => setDialog("add")}>
            Add
          </Button>
          <Tooltip title={editTarget ? "" : "Select exactly one invoice to edit"}>
            <span>
              <Button
                variant="outlined"
                startIcon={<EditOutlinedIcon />}
                onClick={() => setDialog("edit")}
                disabled={!editTarget}
              >
                Edit
              </Button>
            </span>
          </Tooltip>
          <Tooltip title={selected.length ? "" : "Select invoices to delete"}>
            <span>
              <Button
                variant="outlined"
                color="error"
                startIcon={<DeleteOutlineIcon />}
                onClick={() => setDialog("delete")}
                disabled={selected.length === 0}
              >
                Delete
              </Button>
            </span>
          </Tooltip>
        </Stack>
      </Stack>

      {activeFilters.length > 0 && (
        <Box sx={{ display: "flex", gap: 1, flexWrap: "wrap", mb: 1 }}>
          {activeFilters.map(([key, value]) => (
            <Chip
              key={key}
              size="small"
              label={`${FILTER_LABELS[key]}: ${value}`}
              onDelete={() => applyFilters({ ...query.filters, [key]: "" })}
            />
          ))}
        </Box>
      )}

      {loading && slow && (
        <Alert severity="info" sx={{ mb: 1 }}>
          Still loading… If you're using the live demo, its free server sleeps when nobody is using it and takes
          about a minute to wake up. Thanks for waiting!
        </Alert>
      )}

      <InvoiceTable
        rows={data.rows}
        total={data.total}
        query={query}
        onQueryChange={updateQuery}
        selected={selected}
        onSelectedChange={setSelected}
        loading={loading}
        error={error}
        onRetry={reload}
      />

      {dialog === "add" && <AddInvoiceDialog open onClose={closeDialog} onSaved={handleSaved} />}
      {dialog === "edit" && editTarget && (
        <EditInvoiceDialog invoice={editTarget} open onClose={closeDialog} onSaved={handleSaved} />
      )}
      {dialog === "delete" && (
        <DeleteInvoicesDialog slNos={selected} open onClose={closeDialog} onSaved={handleSaved} />
      )}
      {dialog === "search" && (
        <AdvancedSearchDialog
          filters={query.filters}
          open
          onClose={closeDialog}
          onSearch={(filters) => {
            applyFilters(filters);
            closeDialog();
          }}
        />
      )}
      {dialog === "analytics" && <AnalyticsDialog open onClose={closeDialog} />}
    </Paper>
  );
}
