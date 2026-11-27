import { useMemo, useState } from "react";
import { Box, CssBaseline } from "@mui/material";
import { ThemeProvider } from "@mui/material/styles";
import { createAppTheme } from "./theme";
import Header from "./components/Header";
import Footer from "./components/Footer";
import ErrorBoundary from "./components/ErrorBoundary";
import { NotificationsProvider } from "./components/Notifications";
import InvoiceDashboard from "./views/InvoiceDashboard";

const STORAGE_KEY = "colorMode";

function readMode() {
  try {
    return localStorage.getItem(STORAGE_KEY) === "light" ? "light" : "dark";
  } catch {
    return "dark";
  }
}

export default function App() {
  const [mode, setMode] = useState(readMode);
  const theme = useMemo(() => createAppTheme(mode), [mode]);

  const toggleMode = () => {
    const next = mode === "dark" ? "light" : "dark";
    setMode(next);
    try {
      localStorage.setItem(STORAGE_KEY, next);
    } catch {
      // Storage can be unavailable (private mode); the toggle still works for this visit.
    }
  };

  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <NotificationsProvider>
        <Box sx={{ minHeight: "100vh", display: "flex", flexDirection: "column" }}>
          <Header mode={mode} onToggleMode={toggleMode} />
          <Box component="main" sx={{ flex: 1, px: { xs: 1.5, md: 4 }, pb: 3 }}>
            <ErrorBoundary>
              <InvoiceDashboard />
            </ErrorBoundary>
          </Box>
          <Footer />
        </Box>
      </NotificationsProvider>
    </ThemeProvider>
  );
}
