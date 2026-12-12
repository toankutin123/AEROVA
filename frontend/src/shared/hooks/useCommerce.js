import { useEffect, useState } from "react";
import { api } from "../services/auth.js";
import "../styles/commerce.css";
export function useCommerce(path, interval = 30000) {
  const [data, setData] = useState(null),
    [error, setError] = useState(""),
    [revision, setRevision] = useState(0);
  useEffect(() => {
    let live = true,
      fetching = false;
    setData(null);
    setError("");
    const load = async () => {
      if (fetching) return;
      fetching = true;
      try {
        const result = await api(path);
        if (live) {
          setData(result);
          setError("");
        }
      } catch (e) {
        if (live) setError(e.message);
      } finally {
        fetching = false;
      }
    };
    const focus = () => {
      if (!document.hidden) load();
    };
    window.addEventListener("focus", focus);
    document.addEventListener("visibilitychange", focus);
    load();
    const timer = interval ? setInterval(load, interval) : null;
    return () => {
      live = false;
      clearInterval(timer);
      window.removeEventListener("focus", focus);
      document.removeEventListener("visibilitychange", focus);
    };
  }, [path, revision, interval]);
  return {
    data,
    error,
    reload: () => setRevision((v) => v + 1),
  };
}
