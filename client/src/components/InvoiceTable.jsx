import {
  Alert,
  Box,
  Button,
  Checkbox,
  LinearProgress,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  TableSortLabel,
  Typography,
} from "@mui/material";
import { COLUMNS } from "./columns";
import { PAGE_SIZES } from "../constants";
import { formatCount } from "../format";

/**
 * Presentational grid: the dashboard owns the data and query; this renders it
 * and reports sort, page and selection changes.
 */
export default function InvoiceTable({
  rows,
  total,
  query,
  onQueryChange,
  selected,
  onSelectedChange,
  loading,
  error,
  onRetry,
}) {
  const selectedOnPage = rows.filter((row) => selected.includes(row.sl_no)).length;
  const allSelected = rows.length > 0 && selectedOnPage === rows.length;

  const toggleAll = () => onSelectedChange(allSelected ? [] : rows.map((row) => row.sl_no));

  const toggleRow = (slNo) =>
    onSelectedChange(selected.includes(slNo) ? selected.filter((id) => id !== slNo) : [...selected, slNo]);

  const sortBy = (column) =>
    onQueryChange({
      orderBy: column,
      desc: query.orderBy === column ? !query.desc : false,
      page: 0,
    });

  return (
    <Box>
      <Box sx={{ height: 4 }}>{loading && <LinearProgress aria-label="Loading invoices" />}</Box>
      {error && (
        <Alert
          severity="error"
          sx={{ mb: 1 }}
          action={
            <Button color="inherit" size="small" onClick={onRetry}>
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}
      <TableContainer sx={{ maxHeight: "calc(100vh - 330px)", minHeight: 240 }}>
        <Table stickyHeader size="small" aria-label="Invoices">
          <TableHead>
            <TableRow>
              <TableCell padding="checkbox" sx={{ bgcolor: "tableHeader" }}>
                <Checkbox
                  size="small"
                  checked={allSelected}
                  indeterminate={selectedOnPage > 0 && !allSelected}
                  onChange={toggleAll}
                  disabled={rows.length === 0}
                  slotProps={{ input: { "aria-label": "Select all invoices on this page" } }}
                />
              </TableCell>
              {COLUMNS.map((column) => (
                <TableCell
                  key={column.id}
                  align={column.align}
                  sortDirection={query.orderBy === column.id ? (query.desc ? "desc" : "asc") : false}
                  sx={{ bgcolor: "tableHeader", color: "text.secondary" }}
                >
                  <TableSortLabel
                    active={query.orderBy === column.id}
                    direction={query.orderBy === column.id && query.desc ? "desc" : "asc"}
                    onClick={() => sortBy(column.id)}
                  >
                    {column.label}
                  </TableSortLabel>
                </TableCell>
              ))}
            </TableRow>
          </TableHead>
          <TableBody>
            {rows.map((row) => {
              const isSelected = selected.includes(row.sl_no);
              return (
                <TableRow
                  key={row.sl_no}
                  hover
                  selected={isSelected}
                  onClick={() => toggleRow(row.sl_no)}
                  sx={{ cursor: "pointer" }}
                >
                  <TableCell padding="checkbox">
                    <Checkbox
                      size="small"
                      checked={isSelected}
                      onClick={(event) => event.stopPropagation()}
                      onChange={() => toggleRow(row.sl_no)}
                      slotProps={{ input: { "aria-label": `Select invoice ${row.doc_id}` } }}
                    />
                  </TableCell>
                  {COLUMNS.map((column) => (
                    <TableCell key={column.id} align={column.align}>
                      {column.format(row[column.id])}
                    </TableCell>
                  ))}
                </TableRow>
              );
            })}
            {!loading && !error && rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={COLUMNS.length + 1}>
                  <Typography color="text.secondary" sx={{ py: 4, textAlign: "center" }}>
                    No invoices match these filters.
                  </Typography>
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </TableContainer>
      <TablePagination
        component="div"
        count={total}
        page={total === 0 ? 0 : Math.min(query.page, Math.max(0, Math.ceil(total / query.pageSize) - 1))}
        rowsPerPage={query.pageSize}
        rowsPerPageOptions={PAGE_SIZES}
        onPageChange={(_event, page) => onQueryChange({ page })}
        onRowsPerPageChange={(event) => onQueryChange({ pageSize: Number(event.target.value), page: 0 })}
        labelDisplayedRows={({ from, to, count }) => `${formatCount(from)}–${formatCount(to)} of ${formatCount(count)}`}
        sx={{
          "& .MuiTablePagination-toolbar": { px: { xs: 0, sm: 2 } },
          // On phones, keep the page arrows visible by hiding the page-size picker
          "& .MuiTablePagination-selectLabel, & .MuiTablePagination-input": { display: { xs: "none", sm: "flex" } },
        }}
      />
    </Box>
  );
}
