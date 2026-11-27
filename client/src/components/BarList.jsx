import { Box, Typography } from "@mui/material";

/**
 * Labelled horizontal bars on one baseline, with the figure printed on every
 * row so values never depend on colour or hover. One hue for all bars.
 */
export default function BarList({ title, items, emptyText = "No data for these filters." }) {
  const max = Math.max(0, ...items.map((item) => item.value));

  return (
    <Box component="section" aria-label={title}>
      <Typography variant="subtitle2" component="h3" sx={{ mb: 1 }}>
        {title}
      </Typography>
      {items.length === 0 ? (
        <Typography variant="body2" color="text.secondary">
          {emptyText}
        </Typography>
      ) : (
        <Box component="ul" sx={{ listStyle: "none", m: 0, p: 0, display: "grid", gap: 0.75 }}>
          {items.map((item) => (
            <Box
              component="li"
              key={item.label}
              title={`${item.label}: ${item.display}`}
              sx={{
                display: "grid",
                gridTemplateColumns: "64px 1fr auto",
                alignItems: "center",
                gap: 1.5,
              }}
            >
              <Typography variant="body2" color="text.secondary" noWrap>
                {item.label}
              </Typography>
              <Box sx={{ height: 14, borderRadius: 1, bgcolor: "chart.track", overflow: "hidden" }}>
                <Box
                  sx={{
                    height: "100%",
                    width: max > 0 ? `${Math.max((item.value / max) * 100, item.value > 0 ? 1 : 0)}%` : 0,
                    bgcolor: "chart.bar",
                    borderRadius: "0 4px 4px 0",
                  }}
                />
              </Box>
              <Typography variant="body2" sx={{ fontVariantNumeric: "tabular-nums", minWidth: 72, textAlign: "right" }}>
                {item.display}
              </Typography>
            </Box>
          ))}
        </Box>
      )}
    </Box>
  );
}
