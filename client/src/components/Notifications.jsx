import { useCallback, useState } from "react";
import { Alert, Snackbar } from "@mui/material";
import { NotifyContext } from "./useNotify";

/** Renders toasts requested through useNotify(). */
export function NotificationsProvider({ children }) {
  const [toast, setToast] = useState(null);

  const notify = useCallback((message, severity = "info") => {
    setToast({ message, severity, key: Date.now() });
  }, []);

  const close = (_event, reason) => {
    if (reason !== "clickaway") setToast(null);
  };

  return (
    <NotifyContext.Provider value={notify}>
      {children}
      <Snackbar
        key={toast?.key}
        open={Boolean(toast)}
        autoHideDuration={toast?.severity === "error" ? 8000 : 4000}
        onClose={close}
        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
      >
        {toast ? (
          <Alert onClose={close} severity={toast.severity} variant="filled" sx={{ width: "100%" }}>
            {toast.message}
          </Alert>
        ) : undefined}
      </Snackbar>
    </NotifyContext.Provider>
  );
}
