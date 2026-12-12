import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../../services/auth.js";
import { useAuth } from "../../context/AuthContext.jsx";
import { configParams } from "../../data/holidays.js";
import { money, ORIGINS } from "../../data/personalization.js";
import HolidaySocialProof from "../../../user/components/holidays/HolidaySocialProof.jsx";
import "../../../user/styles/personalization.css";
export function RecommendationCards({ data, onRefresh }) {
  const [busy, setBusy] = useState(""),
    [error, setError] = useState(""),
    [hidden, setHidden] = useState([]),
    [liked, setLiked] = useState([]);
  useEffect(() => {
    setHidden([]);
    setLiked([]);
  }, [data]);
  async function feedback(id, action) {
    setBusy(id);
    setError("");
    try {
      await api("/personalization/feedback", "POST", { packageId: id, action });
      if (action === "DISMISS") setHidden((v) => [...v, id]);
      else setLiked((v) => [...v, id]);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy("");
    }
  }
  if (!data) return null;
  const c = data.config;
  return (
    <div className="ai-results">
      <p className="ai-muted">
        {ORIGINS[c.origin]} · {c.date.split("-").reverse().join("/")} ·{" "}
        {c.adults} khách · {c.rooms} phòng tiêu chuẩn · Chưa gồm xe đưa đón
      </p>
      <p className="ai-muted">{data.message}</p>
      {error && (
        <p role="alert" className="portal-alert">
          {error}
        </p>
      )}
      <div className="ai-cards">
        {data.items
          .filter((x) => !hidden.includes(x.id))
          .map((item) => (
            <article className="ai-card" key={item.id}>
              <Link to={`/holidays/${item.id}?${configParams(item.config)}`}>
                <img
                  src={item.image}
                  alt={item.city}
                  loading="lazy"
                  onError={(e) => {
                    e.currentTarget.onerror = null;
                    e.currentTarget.src = "/holidays/danang.jpg";
                  }}
                />
                <span className="ai-card-place">
                  {item.city}
                  <small>{item.nights} đêm</small>
                </span>
              </Link>
              <div className="ai-card-body">
                <HolidaySocialProof social={item.social} compact />
                <h3>{item.title}</h3>
                <ul>
                  {item.reasons.map((r) => (
                    <li key={r}>{r}</li>
                  ))}
                </ul>
                <strong>
                  {money(item.perPerson)} <small>/ người</small>
                </strong>
                <p className="ai-muted">Tổng nhóm: {money(item.total)}</p>
                <Link
                  className="ai-primary"
                  to={`/holidays/${item.id}?${configParams(item.config)}`}
                >
                  Xem gói kỳ nghỉ ↗
                </Link>
                {data.personalized && (
                  <div className="ai-feedback">
                    {data.behaviorLearning && (
                      <button
                        disabled={!!busy || liked.includes(item.id)}
                        onClick={() => feedback(item.id, "LIKE")}
                      >
                        {liked.includes(item.id) ? "Đã quan tâm" : "♡ Quan tâm"}
                      </button>
                    )}
                    <button
                      disabled={!!busy}
                      onClick={() => feedback(item.id, "DISMISS")}
                    >
                      Không phù hợp
                    </button>
                  </div>
                )}
              </div>
            </article>
          ))}
      </div>
      {hidden.length > 0 && (
        <p className="ai-muted">
          Đã ẩn {hidden.length} gói kỳ nghỉ khỏi gợi ý của bạn.{" "}
          {onRefresh && (
            <button className="ai-link" onClick={onRefresh}>
              Tìm lựa chọn khác
            </button>
          )}
        </p>
      )}
    </div>
  );
}
export default function PersonalizedHolidays() {
  const { user } = useAuth();
  const [data, setData] = useState(null),
    [error, setError] = useState(""),
    [revision, setRevision] = useState(0);
  useEffect(() => {
    if (!user) return;
    let live = true;
    setError("");
    setData(null);
    api("/personalization/recommendations", "POST", {})
      .then((d) => {
        if (live) setData(d);
      })
      .catch((e) => {
        if (live) setError(e.message);
      });
    return () => {
      live = false;
    };
  }, [user?.id, revision]);
  useEffect(() => {
    const change = () => setRevision((v) => v + 1);
    window.addEventListener("aerova:preferences-changed", change);
    return () =>
      window.removeEventListener("aerova:preferences-changed", change);
  }, []);
  if (!user) return null;
  return (
    <section className="ai-section holiday-container">
      <div className="ai-section-heading">
        <div>
          <p className="ai-eyebrow">GỢI Ý DÀNH RIÊNG CHO BẠN</p>
          <h2>
            {data?.personalized ? "Dành cho bạn" : "Thêm lựa chọn để khám phá"}
          </h2>
          <p className="ai-muted">
            Một hành trình hợp gu, từ những điều bạn chọn chia sẻ.
          </p>
        </div>
        <div className="ai-actions">
          <Link to="/preferences">Sở thích của tôi</Link>
          <Link className="ai-primary" to="/assistant">
            Hỏi AEROVA AI ✧
          </Link>
        </div>
      </div>
      {error ? (
        <p role="alert">
          {error}{" "}
          <button className="ai-link" onClick={() => setRevision((v) => v + 1)}>
            Thử lại
          </button>
        </p>
      ) : !data ? (
        <p role="status">Đang tìm những kỳ nghỉ phù hợp…</p>
      ) : (
        <RecommendationCards
          data={data}
          onRefresh={() => setRevision((v) => v + 1)}
        />
      )}
    </section>
  );
}
