import { Box, Typography } from "@mui/material";

export default function Footer() {
  return (
    <Box component="footer" sx={{ py: 2, px: 2, textAlign: "center", borderTop: 1, borderColor: "divider" }}>
      <Typography variant="caption" color="text.secondary">
        B2B Invoice Management · React, Java Servlets and a scikit-learn payment-date model
      </Typography>
    </Box>
  );
}
