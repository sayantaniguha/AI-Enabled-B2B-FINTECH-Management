import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    // The servlet and Flask APIs allow CORS from http://localhost:3000 by default.
    port: 3000,
    strictPort: true,
  },
  build: {
    rollupOptions: {
      output: {
        // Libraries change rarely, so browsers can keep them cached across app updates.
        manualChunks(id) {
          if (!id.includes("node_modules")) return undefined;
          return /[\\/]node_modules[\\/](@mui|@emotion)[\\/]/.test(id) ? "mui" : "vendor";
        },
      },
    },
  },
  test: {
    environment: "jsdom",
    setupFiles: "./src/test/setup.js",
    css: false,
  },
});
