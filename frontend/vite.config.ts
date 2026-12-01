import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
export default defineConfig({
  plugins: [react()],
  build: { target: "es2022" },
  server: {
    port: 5173,
    strictPort: true,
    proxy: { "/api": process.env.ECMS_API_ORIGIN ?? "http://127.0.0.1:8080" },
  },
});
