import { useEffect, useState } from "react";
import { api } from "../../shared/services/auth.js";
import { Notice, Loading } from "../../shared/layouts/PortalLayout.jsx";
export function useAdminData(path) {
  const [data, setData] = useState(null),
    [error, setError] = useState(""),
    [revision, setRevision] = useState(0);
  useEffect(() => {
    let active = true;
    setError("");
    api(path)
      .then((d) => {
        if (active) setData(d);
      })
      .catch((e) => {
        if (active) setError(e.message);
      });
    return () => {
      active = false;
    };
  }, [path, revision]);
  return {
    data,
    setData,
    error,
    setError,
    reload: () => setRevision((v) => v + 1),
  };
}
export function LoadState({ state }) {
  return state.error ? (
    <div className="portal-panel">
      <Notice error={state.error} />
      <button className="portal-button" onClick={state.reload}>
        Thử lại
      </button>
    </div>
  ) : (
    <Loading />
  );
}
