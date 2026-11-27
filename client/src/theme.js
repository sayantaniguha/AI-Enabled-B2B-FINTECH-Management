import { createTheme } from "@mui/material/styles";

const brand = "#14AFF1";

export function createAppTheme(mode) {
  const dark = mode === "dark";
  return createTheme({
    palette: {
      mode,
      primary: { main: dark ? brand : "#0a7fb5", contrastText: "#fff" },
      background: dark ? { default: "#1b2733", paper: "#22313f" } : { default: "#eef2f5", paper: "#ffffff" },
      // Single-series bar colour, validated (lightness, chroma, >= 3:1 contrast) against each surface.
      chart: dark ? { bar: "#3987e5", track: "#2c3e4e" } : { bar: "#2a78d6", track: "#e6ebf0" },
      tableHeader: dark ? "#283a46" : "#f3f6f8",
    },
    shape: { borderRadius: 8 },
    typography: {
      fontFamily: '"Inter", "Segoe UI", system-ui, -apple-system, sans-serif',
      button: { textTransform: "none", fontWeight: 600 },
    },
    components: {
      MuiTableCell: {
        styleOverrides: {
          root: { whiteSpace: "nowrap", fontSize: "0.8rem", padding: "6px 10px" },
          head: { fontWeight: 600 },
        },
      },
      MuiButton: { defaultProps: { disableElevation: true } },
    },
  });
}
