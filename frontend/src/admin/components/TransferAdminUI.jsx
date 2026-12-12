import { useEffect, useState } from "react";
import { api } from "../../shared/services/auth.js";
import { Loading, Notice } from "../../shared/layouts/PortalLayout.jsx";
export const STATUS = {
  PENDING: "Chờ duyệt",
  NEEDS_INFO: "Cần bổ sung",
  APPROVED: "Đã duyệt",
  REJECTED: "Từ chối",
  SUSPENDED: "Tạm khóa",
};
export const TRIPS = {
  WAITING_DRIVER: "Đang tìm tài xế",
  ACCEPTED: "Đã có tài xế",
  EN_ROUTE: "Đang đến đón",
  ARRIVED: "Đã đến",
  IN_PROGRESS: "Đang thực hiện",
  COMPLETED: "Hoàn thành",
  CANCELLED: "Đã hủy",
};
export function useData(path) {
  const [data, setData] = useState(null),
    [error, setError] = useState(""),
    [rev, setRev] = useState(0);
  useEffect(() => {
    let live = true;
    api(path)
      .then((v) => live && setData(v))
      .catch((e) => live && setError(e.message));
    return () => (live = false);
  }, [path, rev]);
  return {
    data,
    error,
    reload: () => setRev((v) => v + 1),
  };
}
export function Load({ state }) {
  return state.error ? <Notice error={state.error} /> : <Loading />;
}
