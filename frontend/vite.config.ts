import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";
import { fileURLToPath } from "node:url";

export default defineConfig(({ mode }) => {
  const root = fileURLToPath(new URL("..", import.meta.url));
  const config = loadEnv(mode, root, [
    "ECMS_API_PORT",
    "ECMS_API_ORIGIN",
    "ECMS_WEB_PORT",
    "VITE_NOTIFICATION_TOAST_MS",
  ]);
  return {
    plugins: [react()],
    define: {
      "import.meta.env.VITE_NOTIFICATION_TOAST_MS": JSON.stringify(
        config.VITE_NOTIFICATION_TOAST_MS ?? "",
      ),
    },
    build: { target: "es2022" },
    server: {
      port: Number(config.ECMS_WEB_PORT ?? 5173),
      strictPort: true,
      proxy: {
        "/api":
          config.ECMS_API_ORIGIN ??
          "http://127.0.0.1:" + (config.ECMS_API_PORT ?? 8080),
      },
    },
  };
});
