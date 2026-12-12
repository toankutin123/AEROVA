import { useEffect, useRef, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { useAuth } from "../../../shared/context/AuthContext.jsx";
import { AssistantSession } from "../../pages/ai/AssistantPage.jsx";
import "../../styles/floating-assistant.css";

/** Hội thoại nổi dùng lại API, prompt và quy tắc lưu sở thích của trang trợ lý. */
export default function FloatingAssistant() {
  const { user, checking } = useAuth();
  const { pathname } = useLocation();
  const [open, setOpen] = useState(false);
  const [activated, setActivated] = useState(false);
  const trigger = useRef(null);
  const panel = useRef(null);

  useEffect(() => setOpen(false), [pathname]);
  useEffect(() => {
    if (!open) return;
    panel.current?.querySelector("textarea")?.focus();
    function onKey(e) {
      if (e.key === "Escape") {
        setOpen(false);
        trigger.current?.focus();
      }
    }
    function onPointer(e) {
      if (!panel.current?.contains(e.target) && !trigger.current?.contains(e.target)) setOpen(false);
    }
    window.addEventListener("keydown", onKey);
    document.addEventListener("pointerdown", onPointer);
    return () => {
      window.removeEventListener("keydown", onKey);
      document.removeEventListener("pointerdown", onPointer);
    };
  }, [open]);

  if (checking || pathname.startsWith("/admin") || pathname === "/assistant" || ["/login", "/register", "/forgot-password", "/reset-password"].includes(pathname)) return null;
  return <div className="floating-ai-root">
    {activated && <section ref={panel} className="floating-ai-panel" role="dialog" aria-label="Trợ lý AEROVA AI" hidden={!open}>
      <header><div><span>✧ AEROVA AI</span><strong>Trợ lý hành trình</strong></div><button type="button" aria-label="Đóng trợ lý" onClick={() => { setOpen(false); trigger.current?.focus(); }}>×</button></header>
      {user ? <AssistantSession key={user.id} compact /> : <div className="floating-ai-guest"><p>Đăng nhập để trợ lý tìm gói kỳ nghỉ hợp gu và dùng sở thích đã lưu của bạn.</p><Link to="/login">Đăng nhập để bắt đầu →</Link></div>}
      {user && <footer><Link to="/assistant" onClick={() => setOpen(false)}>Mở trang trợ lý đầy đủ ↗</Link></footer>}
    </section>}
    <button ref={trigger} className="floating-ai-trigger" type="button" aria-label={open ? "Đóng trợ lý AI" : "Mở trợ lý AI"} aria-expanded={open} onClick={() => { setActivated(true); setOpen((value) => !value); }}>
      <span aria-hidden="true">✧</span><b>Hỏi AEROVA AI</b>
    </button>
  </div>;
}
