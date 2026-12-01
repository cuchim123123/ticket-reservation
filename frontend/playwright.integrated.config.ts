import { defineConfig } from "@playwright/test";
export default defineConfig({
  testDir: "tests/integrated",
  timeout: 90000,
  expect: { timeout: 10000 },
  use: {
    baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173",
    viewport: { width: 1440, height: 1000 },
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
  },
  workers: 1,
  reporter: [["list"]],
});
