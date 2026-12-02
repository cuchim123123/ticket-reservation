import {
  createContext,
  useContext,
  useEffect,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type {
  Commands,
  CommandResults,
  Reads,
  ReadParams,
} from "../api/contracts/api";
import { ApiError, type User } from "../api/contracts/types";
import { ErrorMessage } from "../shared/ui";
import { api, subscribe } from "../api/client";
const ACTION_TOAST_MS = 5000;

const AppContext = createContext<{
  user: User | null;
  announce: (message: string) => void;
}>({ user: null, announce: () => {} });
export const useApp = () => useContext(AppContext);
export function StateProvider({ children }: { children: ReactNode }) {
  const client = useQueryClient(),
    me = useQuery({ queryKey: ["api", "me"], queryFn: () => api.read("me") });
  const [message, setMessage] = useState("");
  const previousUser = useRef<User | null>(null);
  useEffect(() => {
    if (!me.isSuccess) return;
    const old = previousUser.current;
    const next = me.data ?? null;
    if (old && (old.id !== next?.id || old.role !== next?.role)) {
      void client.cancelQueries({ predicate: (q) => q.queryKey[1] === old.id });
      client.removeQueries({ predicate: (q) => q.queryKey[1] === old.id });
    }
    previousUser.current = next;
  }, [me.isSuccess, me.data, client]);
  useEffect(
    () =>
      subscribe(() => {
        void client.invalidateQueries();
      }),
    [client],
  );
  useEffect(() => {
    if (!message) return;
    const t = setTimeout(() => setMessage(""), ACTION_TOAST_MS);
    return () => clearTimeout(t);
  }, [message]);
  if (me.isPending)
    return (
      <div className="boot" role="status">
        Opening ECMS…
      </div>
    );
  if (me.isError)
    return (
      <div className="boot">
        <p>Unable to open your session.</p>
        <ErrorMessage error={me.error} />
        <button onClick={() => void me.refetch()}>Retry</button>
      </div>
    );
  return (
    <AppContext.Provider
      value={{ user: me.data ?? null, announce: setMessage }}
    >
      {children}
      <div className={"toast " + (message ? "visible" : "")} role="status">
        {message}
      </div>
    </AppContext.Provider>
  );
}
export function useRead<K extends keyof Reads>(
  key: K,
  params: ReadParams = {},
  enabled = true,
) {
  const { user } = useApp();
  const client = useQueryClient();
  return useQuery({
    queryKey: ["api", user?.id ?? "public", key, params, user?.role],
    placeholderData: (previous, query) => {
      if (!key.endsWith("Page") || !query) return undefined;
      const [, identity, read, old, role] = query.queryKey;
      const scope = old as ReadParams | undefined;
      return identity === (user?.id ?? "public") &&
        role === user?.role &&
        read === key &&
        scope?.id === params.id &&
        scope?.kind === params.kind &&
        scope?.audience === params.audience &&
        scope?.sessionId === params.sessionId &&
        scope?.history === params.history
        ? previous
        : undefined;
    },
    queryFn: async () => {
      try {
        return await api.read(key, params);
      } catch (error) {
        if (
          error instanceof ApiError &&
          (error.status === 401 || error.status === 403)
        )
          void client.invalidateQueries({ queryKey: ["api", "me"] });
        throw error;
      }
    },
    enabled,
  });
}
export function useAction<K extends keyof Commands>(
  key: K,
  message: string | ((input: Commands[K]) => string) = "Changes saved",
) {
  const client = useQueryClient(),
    { announce } = useApp();
  const mutation = useMutation({
    mutationFn: (input: Commands[K]) => api.command(key, input),
    onSuccess: async (_result, input) => {
      if (key === "login" || key === "logout") {
        await client.cancelQueries();
        client.clear();
      }
      await client.invalidateQueries();
      const feedback = typeof message === "function" ? message(input) : message;
      if (feedback) announce(feedback);
    },
    onError: (error: Error) => {
      if (
        error instanceof ApiError &&
        (error.status === 401 ||
          error.status === 403 ||
          ["PLACE_AVAILABLE", "EVENT_FULL", "SESSION_FULL"].includes(
            error.code,
          ))
      )
        void client.invalidateQueries();
    },
    retry: false,
  });
  async function run(
    input: Commands[K],
  ): Promise<CommandResults[K] | undefined> {
    try {
      return await mutation.mutateAsync(input);
    } catch {
      return undefined;
    }
  }
  return { ...mutation, run };
}
