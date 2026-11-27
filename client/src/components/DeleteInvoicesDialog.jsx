import { useState } from "react";
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle } from "@mui/material";
import { deleteInvoices } from "../api";

export default function DeleteInvoicesDialog({ slNos, open, onClose, onSaved }) {
  const [error, setError] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const count = slNos.length;

  const confirm = async () => {
    setDeleting(true);
    setError(null);
    try {
      // One request for all rows, instead of one per row.
      const result = await deleteInvoices(slNos);
      onSaved(`Deleted ${result.deleted} invoice${result.deleted === 1 ? "" : "s"}`);
    } catch (err) {
      setError(err.message);
    } finally {
      setDeleting(false);
    }
  };

  return (
    <Dialog open={open} onClose={onClose} maxWidth="xs" fullWidth>
      <DialogTitle>
        Delete {count} invoice{count === 1 ? "" : "s"}?
      </DialogTitle>
      <DialogContent>
        {error && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {error}
          </Alert>
        )}
        <DialogContentText>
          The selected invoice{count === 1 ? "" : "s"} will be removed from the dashboard and the analytics.
        </DialogContentText>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} autoFocus>
          Cancel
        </Button>
        <Button color="error" variant="contained" onClick={confirm} loading={deleting}>
          Delete
        </Button>
      </DialogActions>
    </Dialog>
  );
}
