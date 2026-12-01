import { seed, type State } from "./seed";
let database: Promise<IDBDatabase> | undefined;
function open() {
  database ??= new Promise<IDBDatabase>((resolve, reject) => {
    const r = indexedDB.open("ecms-demo-v1", 1);
    r.onupgradeneeded = () => r.result.createObjectStore("system");
    r.onsuccess = () => resolve(r.result);
    r.onerror = () => reject(r.error);
  });
  return database;
}
export async function transaction<T>(
  change: (state: State) => T,
  write = true,
): Promise<T> {
  const db = await open();
  return new Promise<T>((resolve, reject) => {
    const tx = db.transaction("system", write ? "readwrite" : "readonly");
    const store = tx.objectStore("system");
    const request = store.get("state");
    let result: T;
    let failure: unknown;
    request.onsuccess = () => {
      try {
        const state = (request.result as State | undefined) ?? seed();
        result = change(state);
        if (write) store.put(state, "state");
      } catch (error) {
        failure = error;
        tx.abort();
      }
    };
    tx.oncomplete = () => resolve(result);
    tx.onabort = () =>
      reject(
        failure ??
          tx.error ??
          new Error("Browser storage was interrupted. Please try again."),
      );
    tx.onerror = () => reject(failure ?? tx.error);
  });
}
export async function resetStore() {
  await transaction((state) =>
    Object.assign(state, seed(state.meta.generation + 1)),
  );
}
