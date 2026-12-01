import { createHttpApi } from "./http/adapter";
export const isDemo = import.meta.env.VITE_API_MODE === "mock";
const listeners = new Set<() => void>();
const channel =
  isDemo && typeof BroadcastChannel !== "undefined"
    ? new BroadcastChannel("ecms-changes")
    : null;
const emit = () => listeners.forEach((fn) => fn());
channel?.addEventListener("message", emit);
function changed() {
  channel?.postMessage("changed");
  emit();
}
const mock = isDemo ? await import("./mock/adapter") : null;
export const api = mock
  ? mock.createMockApi(sessionStorage, changed)
  : createHttpApi();
export function subscribe(fn: () => void) {
  listeners.add(fn);
  return () => {
    listeners.delete(fn);
  };
}
export const demo = isDemo
  ? {
      accounts: (await import("./mock/seed")).demoAccounts,
      password: (await import("./mock/seed")).demoPassword,
      reset: async () => {
        await mock?.resetDemo();
        sessionStorage.removeItem("ecms-session");
        changed();
      },
    }
  : null;
