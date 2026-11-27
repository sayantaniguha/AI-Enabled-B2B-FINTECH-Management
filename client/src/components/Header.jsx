import { Box, IconButton, Tooltip, Typography } from "@mui/material";
import DarkModeOutlined from "@mui/icons-material/DarkModeOutlined";
import LightModeOutlined from "@mui/icons-material/LightModeOutlined";
import ReceiptLongOutlined from "@mui/icons-material/ReceiptLongOutlined";

export default function Header({ mode, onToggleMode }) {
  const nextMode = mode === "dark" ? "light" : "dark";
  return (
    <Box
      component="header"
      sx={{ display: "flex", alignItems: "center", gap: 1.5, px: { xs: 1.5, md: 4 }, py: 2.5 }}
    >
      <ReceiptLongOutlined color="primary" sx={{ fontSize: 34 }} aria-hidden />
      <Box sx={{ flex: 1, minWidth: 0 }}>
        <Typography variant="h5" component="h1" sx={{ fontWeight: 700, lineHeight: 1.2 }}>
          B2B Invoice Management
        </Typography>
        <Typography variant="body2" color="text.secondary">
          Accounts receivable with predicted payment dates
        </Typography>
      </Box>
      <Tooltip title={`Switch to ${nextMode} mode`}>
        <IconButton onClick={onToggleMode} aria-label={`Switch to ${nextMode} mode`}>
          {mode === "dark" ? <LightModeOutlined /> : <DarkModeOutlined />}
        </IconButton>
      </Tooltip>
    </Box>
  );
}
