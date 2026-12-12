import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import { api, authApi } from "../services/auth.js";
import { useLocation } from "react-router-dom";
const AuthContext = createContext(null);
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [checking, setChecking] = useState(true);
  const [checkError, setCheckError] = useState("");
  const [loggingOut, setLoggingOut] = useState(false);
  const [driverAccess, setDriverAccess] = useState(null);
  const [driverLoading, setDriverLoading] = useState(true);
  const location = useLocation();
  useEffect(() => {
    if (location.pathname === "/") setLoggingOut(false);
  }, [location.pathname]);
  const revision = useRef(0);
  const refresh = useCallback(async () => {
    const current = ++revision.current;
    try {
      const account = await authApi.me();
      if (current !== revision.current) return;
      setUser(account);
      setCheckError("");
    } catch (e) {
      if (current !== revision.current) return;
      if (e.status === 401) {
        setUser(null);
        setCheckError("");
      } else setCheckError(e.message);
    } finally {
      if (current === revision.current) setChecking(false);
    }
  }, []);
  useEffect(() => {
    refresh();
    window.addEventListener("focus", refresh);
    window.addEventListener("aerova:session-check", refresh);
    return () => {
      window.removeEventListener("focus", refresh);
      window.removeEventListener("aerova:session-check", refresh);
    };
  }, [refresh]);
  // Lấy trạng thái duyệt từ server theo đúng phiên đang đăng nhập; cập nhật khi đăng ký hoặc quay lại tab.
  useEffect(() => {
    if (!user?.id) {
      setDriverAccess(null);
      setDriverLoading(false);
      return;
    }
    let active = true;
    setDriverAccess(null);
    setDriverLoading(true);
    async function load() {
      try {
        const result = await api("/driver/access");
        if (active) setDriverAccess(result);
      } catch {
        if (active) setDriverAccess(null);
      } finally {
        if (active) setDriverLoading(false);
      }
    }
    load();
    window.addEventListener("focus", load);
    window.addEventListener("aerova:driver-changed", load);
    return () => {
      active = false;
      window.removeEventListener("focus", load);
      window.removeEventListener("aerova:driver-changed", load);
    };
  }, [user?.id]);
  const value = useMemo(
    () => ({
      user,
      checking,
      checkError,
      refresh,
      loggingOut,
      driverAccess,
      driverLoading,
      async login(data) {
        ++revision.current;
        try {
          const account = await authApi.login(data);
          ++revision.current;
          setUser(account);
          setCheckError("");
          return account;
        } finally {
          setChecking(false);
        }
      },
      async logout() {
        setLoggingOut(true);
        try {
          await authApi.logout();
          ++revision.current;
          setUser(null);
          setCheckError("");
          setChecking(false);
        } catch (error) {
          setLoggingOut(false);
          throw error;
        }
      },
    }),
    [user, checking, checkError, refresh, loggingOut, driverAccess, driverLoading],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
export const useAuth = () => useContext(AuthContext);
