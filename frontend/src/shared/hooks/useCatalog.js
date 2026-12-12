import { useCallback, useEffect, useState } from "react";
import { api } from "../services/auth.js";
import { readHolidayCatalog } from "../data/holidayCatalog.js";
export default function useCatalog() {
  const [state, setState] = useState({
    packages: [],
    loading: true,
    error: "",
  });
  const [attempt, setAttempt] = useState(0);
  const reload = useCallback(() => setAttempt((v) => v + 1), []);
  useEffect(() => {
    let active = true;
    async function load() {
      try {
        const data = readHolidayCatalog(await api("/holidays"));
        if (active)
          setState({
            packages: data,
            loading: false,
            error: "",
          });
      } catch (e) {
        if (active)
          setState({
            packages: [],
            loading: false,
            error: e.message,
          });
      }
    }
    load();
    window.addEventListener("focus", load);
    return () => {
      active = false;
      window.removeEventListener("focus", load);
    };
  }, [attempt]);
  return {
    ...state,
    reload,
  };
}
