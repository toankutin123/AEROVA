import { useState, useRef } from "react";
import {
  Link,
  useParams,
  useSearchParams,
  useNavigate,
} from "react-router-dom";
import { useAuth } from "../../../shared/context/AuthContext.jsx";
import { api } from "../../../shared/services/auth.js";
import PortalLayout, {
  Notice,
  Loading,
} from "../../../shared/layouts/PortalLayout.jsx";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import {
  configFrom,
  quote,
  validateConfig,
} from "../../../shared/data/holidays.js";
import { Summary } from "../../../shared/features/holidays/OrderSummary.jsx";
export function HolidayCheckout() {
  const { id } = useParams(),
    [params] = useSearchParams(),
    navigate = useNavigate(),
    { user } = useAuth();
  const state = useCommerce(`/holidays/${id}`, 0);
  const [contact, setContact] = useState({
    contactName: user.name || "",
    contactEmail: user.email || "",
    contactPhone: user.phone || "",
  });
  const [agreed, setAgreed] = useState(false),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const request = useRef(null);
  const pkg = state.data;
  let config = configFrom(params);
  if (pkg?.airport === config.origin)
    config = {
      ...config,
      origin: config.origin === "HAN" ? "SGN" : "HAN",
    };
  let price = null,
    invalid = "";
  if (pkg) {
    invalid = validateConfig(config);
    if (!invalid) {
      try {
        price = quote(pkg, config);
      } catch (e) {
        invalid = e.message;
      }
    }
  }
  async function create(e) {
    e.preventDefault();
    if (!agreed || invalid || busy) return;
    setBusy(true);
    setError("");
    const body = {
      packageId: id,
      config,
      ...contact,
    };
    const signature = JSON.stringify(body);
    if (request.current?.signature !== signature)
      request.current = {
        signature,
        key: crypto.randomUUID(),
      };
    try {
      const order = await api("/holiday-orders", "POST", {
        ...body,
        requestKey: request.current.key,
      });
      navigate(`/holiday-orders/${order.id}`);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <PortalLayout title="Đặt gói kỳ nghỉ" eyebrow="AEROVA · THANH TOÁN MÔ PHỎNG">
      <Notice error={error || state.error || invalid} />
      {!pkg ? (
        <Loading />
      ) : (
        <section className="portal-panel">
          {price && (
            <Summary
              p={{
                ...pkg,
                config,
                flights: price.flights,
                stayTotal: price.stay,
                transferTotal: price.transfer,
                total: price.total,
                returnDate: price.returnDate,
              }}
            />
          )}
          <form className="portal-form" onSubmit={create}>
            <h3>Thông tin người liên hệ</h3>
            <div className="portal-form-grid">
              {[
                ["contactName", "Họ tên", "text"],
                ["contactEmail", "Thư điện tử", "email"],
                ["contactPhone", "Số điện thoại", "tel"],
              ].map(([key, label, type]) => (
                <label key={key}>
                  {label}
                  <input
                    required
                    type={type}
                    maxLength={
                      key === "contactName"
                        ? 80
                        : key === "contactEmail"
                          ? 254
                          : 20
                    }
                    pattern={
                      key === "contactPhone"
                        ? "[+0-9][0-9 ()\\-]{7,19}"
                        : undefined
                    }
                    value={contact[key]}
                    onChange={(e) =>
                      setContact({
                        ...contact,
                        [key]: e.target.value,
                      })
                    }
                  />
                </label>
              ))}
            </div>
            <p>
              Giá được chốt khi tạo đơn; kiểm tra tổng tiền ở bước thanh toán.
              Đơn giữ giá trong 30 phút. Giá gồm vé khứ hồi, lưu trú và đưa đón
              nếu đã chọn.
            </p>
            <label className="holiday-checkout-consent">
              <input
                type="checkbox"
                checked={agreed}
                onChange={(e) => setAgreed(e.target.checked)}
              />{" "}
              Tôi đồng ý: đây là thanh toán mô phỏng, không phát hành vé/phòng
              hay đặt xe thật. Có thể hủy và hoàn đủ tiền mô phỏng trước ngày khởi
              hành; từ ngày khởi hành không hỗ trợ hoàn.
            </label>
            <div className="portal-actions">
              <button
                className="portal-button"
                disabled={busy || !agreed || !!invalid}
              >
                {busy ? "Đang tạo đơn…" : "Tạo đơn & tiếp tục thanh toán"}
              </button>
              <Link to={`/holidays/${id}?${params}`}>Quay lại điều chỉnh</Link>
            </div>
          </form>
        </section>
      )}
    </PortalLayout>
  );
}
