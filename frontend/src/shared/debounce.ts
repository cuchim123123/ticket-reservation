import { useEffect, useState } from "react";

const SEARCH_DELAY_MS = 300;

export function useDebouncedSearch(value: string) {
  const [settled, setSettled] = useState(value);
  useEffect(() => {
    const timer = window.setTimeout(() => setSettled(value), SEARCH_DELAY_MS);
    return () => window.clearTimeout(timer);
  }, [value]);
  return settled;
}
