import FlightTransferBooking from "./FlightTransferBooking.jsx";
import { vehicleNames } from "../../../shared/i18n/vi.js";
import TravelSticker from "../../../shared/components/illustrations/TravelSticker.jsx";
import TransferProgress from "../../../shared/components/cinema/TransferProgress.jsx";
import {
  DRIVER_JOB_FILTERS,
  filterDriverJobs,
  TRANSFER_REGIONS,
  transferQuote,
} from "../../../shared/data/transfers.js";
import { TransferFare } from "../../../shared/features/transfers/TransferFare.jsx";
import { useEffect, useRef, useState } from "react";
import { Link, Navigate, useLocation } from "react-router-dom";
import PortalLayout, {
  Loading,
  Notice,
} from "../../../shared/layouts/PortalLayout.jsx";
import { api } from "../../../shared/services/auth.js";
import { useAuth } from "../../../shared/context/AuthContext.jsx";
import { currency } from "../../../shared/data/holidays.js";
import DailyNotifications from "../../../shared/features/notification/DailyNotifications.jsx";
import { TransferFeedback } from "../../../shared/features/transfers/TransferFeedback.jsx";
import DriverDashboard from "../driver/DriverDashboard.jsx";
import { DriverStats } from "../../../shared/features/driver/DriverDashboardContent.jsx";
const AIRPORTS = {
  HAN: "Nội Bài · Hà Nội",
  SGN: "Tân Sơn Nhất · TP.HCM",
  DAD: "Đà Nẵng",
  PQC: "Phú Quốc",
  DLI: "Liên Khương · Đà Lạt",
};
const VEHICLES = {
  SEDAN: "Xe con · tối đa 3 khách",
  SUV: "Xe gầm cao · tối đa 4 khách",
  MPV: "Xe đa dụng · tối đa 6 khách",
  VAN: "Van · tối đa 14 khách",
};
const STATUS = {
  WAITING_DRIVER: "Đang tìm tài xế",
  ACCEPTED: "Đã có tài xế",
  EN_ROUTE: "Tài xế đang đến",
  ARRIVED: "Tài xế đã đến",
  IN_PROGRESS: "Đang thực hiện",
  COMPLETED: "Hoàn thành",
  CANCELLED: "Đã hủy",
};
const DRIVER_STATUS = {
  PENDING: "Chờ quản trị viên duyệt",
  NEEDS_INFO: "Cần bổ sung",
  APPROVED: "Đã duyệt",
  REJECTED: "Đã từ chối",
  SUSPENDED: "Tạm khóa",
};
const tomorrow = () => {
  const d = new Date();
  d.setDate(d.getDate() + 2);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
};
export default function TransferPage() {
  const path = useLocation().pathname;
  const { driverAccess, driverLoading } = useAuth();
  if (path === "/driver/jobs" || path === "/driver/dashboard") {
    if (driverLoading) return <PortalLayout title="Khu vực tài xế"><Loading /></PortalLayout>;
    if (!driverAccess) return <PortalLayout title="Khu vực tài xế"><section className="portal-panel"><h2>Chưa kiểm tra được hồ sơ tài xế</h2><button className="portal-button" onClick={() => window.dispatchEvent(new Event("aerova:driver-changed"))}>Thử lại</button></section></PortalLayout>;
    if (!driverAccess?.approved) return <Navigate to="/driver/register" replace />;
  }
  if (path === "/driver/register") return <DriverRegistration />;
  if (path === "/driver/jobs") return <DriverJobs />;
  if (path === "/driver/dashboard") return <DriverDashboard />;
  if (path === "/notifications") return <DailyNotifications />;
  if (path === "/transfers/new" || /^\/transfers\/\d+\/edit$/.test(path))
    return <FlightTransferBooking key={path} legacyEditor={<LegacyTransferBooking />} />;
  return <MyTransfers />;
}
function DriverRegistration() {
  const { user } = useAuth();
  const [profile, setProfile] = useState(null),
    [editing, setEditing] = useState(false),
    [error, setError] = useState(""),
    [success, setSuccess] = useState(""),
    [busy, setBusy] = useState(false);
  const [form, setForm] = useState({
    fullName: user.name,
    phone: user.phone || "",
    address: "",
    dateOfBirth: "",
    version: 0,
    hasChildSeat: false,
    citizenId: "",
    licenseNumber: "",
    licenseClass: "B2",
    licenseExpiry: "",
    plateNumber: "",
    vehicleBrand: "",
    vehicleModel: "",
    vehicleColor: "",
    vehicleType: "MPV",
    passengerCapacity: 6,
    serviceArea: "HAN",
    luggageCapacity: 5,
    profilePhoto: "",
    citizenFront: "",
    citizenBack: "",
    licensePhoto: "",
    registrationPhoto: "",
    vehiclePhoto: "",
  });
  useEffect(() => {
    api("/driver/profile")
      .then((p) => {
        setProfile(p);
        if (p.registered) {
          setForm((f) => ({
            ...f,
            ...p,
          }));
          setEditing(["NEEDS_INFO", "REJECTED"].includes(p.status));
        }
      })
      .catch((e) => setError(e.message));
  }, []);
  async function file(key, file) {
    if (!file) return;
    if (file.size > 1572864) {
      setError("Mỗi ảnh không quá 1,5 MB.");
      return;
    }
    if (!["image/jpeg", "image/png"].includes(file.type)) {
      setError("Chỉ nhận ảnh JPG hoặc PNG.");
      return;
    }
    const value = await new Promise((resolve, reject) => {
      const r = new FileReader();
      r.onload = () => resolve(r.result);
      r.onerror = reject;
      r.readAsDataURL(file);
    });
    setForm((v) => ({
      ...v,
      [key]: value,
    }));
  }
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      const p = await api("/driver/profile", "POST", form);
      setProfile(p);
      window.dispatchEvent(new Event("aerova:driver-changed"));
      setEditing(false);
      setSuccess(
        "Đã gửi hồ sơ. Admin sẽ đối chiếu giấy tờ và gọi số điện thoại bạn đăng ký trước khi duyệt.",
      );
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!profile)
    return (
      <PortalLayout title="Đăng ký tài xế">
        <Notice error={error} />
        {!error && <Loading />}
      </PortalLayout>
    );
  const showForm = !profile.registered || editing;
  return (
    <PortalLayout
      title="Đồng hành cùng những chuyến đi."
      eyebrow="ĐỐI TÁC TÀI XẾ AEROVA"
    >
      <Notice error={error} success={success} />
      {profile?.registered && (
        <section className="portal-panel driver-status">
          <div>
            <span
              className={`portal-chip driver-${profile.status?.toLowerCase()}`}
            >
              {DRIVER_STATUS[profile.status]}
            </span>
            <h2>Hồ sơ tài xế của bạn</h2>
            <p>
              {profile.vehicleBrand} {profile.vehicleModel} ·{" "}
              {profile.plateNumber} · {profile.passengerCapacity} khách
            </p>
            {profile.reason && (
              <p className="portal-alert">
                Phản hồi từ quản trị viên: {profile.reason}
              </p>
            )}
          </div>
          {["NEEDS_INFO", "REJECTED"].includes(profile.status) && !editing && (
            <button className="portal-button" onClick={() => setEditing(true)}>
              Sửa và gửi lại
            </button>
          )}
          {profile.status === "APPROVED" && !editing && (
            <button
              className="portal-text-button"
              onClick={() => setEditing(true)}
            >
              Cập nhật hồ sơ (duyệt lại)
            </button>
          )}
          {profile.status === "APPROVED" && (
            <Link className="portal-button" to="/driver/jobs">
              Mở khu vực tài xế ↗
            </Link>
          )}
        </section>
      )}
      {showForm && (
        <form className="portal-form driver-application" onSubmit={submit}>
          <section className="portal-panel">
            <p className="portal-eyebrow">01 / THÔNG TIN CÁ NHÂN</p>
            <h2>Người cầm lái.</h2>
            <div className="portal-form-grid">
              {text("fullName", "Họ và tên", form, setForm)}
              {text("dateOfBirth", "Ngày sinh", form, setForm, "date")}
              {text("phone", "Số điện thoại xác nhận", form, setForm, "tel")}
              {text("address", "Địa chỉ liên hệ", form, setForm)}
              {text(
                "citizenId",
                "Số căn cước công dân",
                form,
                setForm,
                "text",
                "[0-9]{9,12}",
              )}
              {text("licenseNumber", "Số giấy phép lái xe", form, setForm)}
              {text(
                "licenseClass",
                "Hạng bằng (theo giấy phép)",
                form,
                setForm,
              )}
              <label>
                Ngày hết hạn bằng lái
                <input
                  type="date"
                  value={form.licenseExpiry || ""}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      licenseExpiry: e.target.value,
                    })
                  }
                  required
                />
              </label>
            </div>
          </section>
          <section className="portal-panel">
            <p className="portal-eyebrow">02 / PHƯƠNG TIỆN</p>
            <h2>Chiếc xe sẽ đồng hành.</h2>
            <label className="driver-consent">
              <input
                type="checkbox"
                checked={form.hasChildSeat}
                onChange={(e) =>
                  setForm({
                    ...form,
                    hasChildSeat: e.target.checked,
                  })
                }
              />{" "}
              Có ghế trẻ em
            </label>
            <div className="portal-form-grid">
              {text("plateNumber", "Biển số xe", form, setForm)}
              {text("vehicleBrand", "Hãng xe", form, setForm)}
              {text("vehicleModel", "Dòng xe", form, setForm)}
              {text("vehicleColor", "Màu xe", form, setForm)}
              <label>
                Loại xe
                <select
                  aria-label="Loại xe"
                  value={form.vehicleType}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      vehicleType: e.target.value,
                    })
                  }
                >
                  {Object.entries(VEHICLES).map(([v, l]) => (
                    <option key={v} value={v}>
                      {l}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Số khách tối đa
                <input
                  type="number"
                  min="1"
                  max="15"
                  value={form.passengerCapacity}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      passengerCapacity: Number(e.target.value),
                    })
                  }
                  required
                />
                <small>Không tính ghế tài xế.</small>
              </label>
              <label>
                Khu vực hoạt động
                <select
                  aria-label="Khu vực hoạt động"
                  value={form.serviceArea}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      serviceArea: e.target.value,
                    })
                  }
                >
                  {Object.entries(TRANSFER_REGIONS).map(([v, l]) => (
                    <option key={v} value={v}>
                      {l}
                    </option>
                  ))}
                </select>
                <small>
                  Chỉ nhận chuyến có điểm đón trong vùng đã đăng ký. Đổi vùng
                  cần quản trị viên duyệt lại.
                </small>
              </label>
              <label>
                Số vali lớn tối đa
                <input
                  type="number"
                  min="0"
                  max="20"
                  value={form.luggageCapacity}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      luggageCapacity: Number(e.target.value),
                    })
                  }
                  required
                />
              </label>
            </div>
          </section>
          <section className="portal-panel">
            <p className="portal-eyebrow">03 / GIẤY TỜ & HÌNH ẢNH</p>
            <h2>Đủ thông tin để xác minh.</h2>
            <p className="portal-caption">
              JPG/PNG, tối đa 1,5 MB mỗi ảnh. Giấy tờ chỉ dành cho bạn và quản trị viên;
              khách chỉ thấy căn cước đã che.
            </p>
            <div className="driver-files">
              {[
                ["profilePhoto", "Ảnh đại diện"],
                ["citizenFront", "CCCD mặt trước"],
                ["citizenBack", "CCCD mặt sau"],
                ["licensePhoto", "Giấy phép lái xe"],
                ["registrationPhoto", "Đăng ký xe"],
                ["vehiclePhoto", "Ảnh xe thực tế"],
              ].map(([key, label]) => (
                <label key={key}>
                  {label}
                  <input
                    type="file"
                    accept="image/png,image/jpeg"
                    required={!form[key]}
                    onChange={(e) => file(key, e.target.files[0])}
                  />
                  {form[key] && (
                    <>
                      <img
                        className="driver-upload-preview"
                        src={form[key]}
                        alt={label}
                      />
                      <span>✓ Đã chọn ảnh</span>
                    </>
                  )}
                </label>
              ))}
            </div>
            <label className="driver-consent">
              <input type="checkbox" required /> Tôi xác nhận thông tin đúng và
              đồng ý để quản trị viên AEROVA liên hệ số điện thoại nhằm đối chiếu hồ sơ.
            </label>
            <button className="portal-button" disabled={busy}>
              {busy ? "Đang gửi hồ sơ…" : "Gửi hồ sơ chờ duyệt"} →
            </button>
          </section>
        </form>
      )}
    </PortalLayout>
  );
}
function text(key, label, form, setForm, type = "text", pattern) {
  return (
    <label key={key}>
      {label}
      <input
        type={type}
        value={form[key] || ""}
        pattern={pattern}
        onChange={(e) =>
          setForm({
            ...form,
            [key]: e.target.value,
          })
        }
        required
        maxLength={
          {
            fullName: 80,
            phone: 20,
            contactPhone: 20,
            contactName: 80,
            citizenId: 12,
            licenseNumber: 30,
            licenseClass: 8,
            plateNumber: 15,
            vehicleBrand: 50,
            vehicleModel: 60,
            vehicleColor: 30,
          }[key] || 250
        }
      />
    </label>
  );
}
function LegacyTransferBooking() {
  const { user } = useAuth();
  const location = useLocation(),
    path = location.pathname;
  const prefill = new URLSearchParams(location.search);
  const airport = AIRPORTS[prefill.get("airport")]
    ? prefill.get("airport")
    : "HAN";
  const editId = /^\/transfers\/(\d+)\/edit$/.exec(path)?.[1];
  const rates = useLoad("/transfers/rates", false);
  const original = useLoad(editId ? `/transfers/${editId}` : null, false);
  const [loaded, setLoaded] = useState(!editId);
  const [error, setError] = useState(""),
    [success, setSuccess] = useState(null),
    [busy, setBusy] = useState(false);
  const [form, setForm] = useState({
    direction: "TO_AIRPORT",
    airport,
    pickupRegion: airport,
    routeId: "",
    pickupDate: /^\d{4}-\d{2}-\d{2}$/.test(prefill.get("pickupDate") || "")
      ? prefill.get("pickupDate")
      : tomorrow(),
    pickupTime: /^\d{2}:\d{2}$/.test(prefill.get("pickupTime") || "")
      ? prefill.get("pickupTime")
      : "08:00",
    pickupAddress: "",
    dropoffAddress: `Sân bay ${AIRPORTS[airport]}`,
    flightCode: (prefill.get("flightCode") || "").slice(0, 20),
    passengers: 2,
    largeLuggage: 1,
    smallLuggage: 1,
    vehicleType: "SEDAN",
    contactName: user.name,
    contactPhone: user.phone || "",
    childSeat: false,
    note: "",
  });
  useEffect(() => {
    if (editId && original.data && !loaded) {
      setForm({
        ...original.data,
        pickupTime: original.data.pickupTime.slice(0, 5),
      });
      setLoaded(true);
    }
  }, [original.data, editId, loaded]);
  const fare = transferQuote(form, rates.data);
  const region = rates.data?.regions?.find((r) => r.code === form.airport);
  const estimate = fare?.total;
  function change(key, value) {
    setForm((v) => {
      const next = {
        ...v,
        [key]: value,
      };
      if (key === "airport") {
        next.routeId = "";
        next.pickupRegion = value;
        next.pickupAddress =
          v.direction === "FROM_AIRPORT"
            ? `Nhà ga đến, Sân bay ${AIRPORTS[value]}`
            : "";
        next.dropoffAddress =
          v.direction === "TO_AIRPORT"
            ? `Nhà ga đi, Sân bay ${AIRPORTS[value]}`
            : "";
      }
      if (key === "routeId") {
        next[
          v.direction === "TO_AIRPORT" ? "pickupAddress" : "dropoffAddress"
        ] = "";
      }
      return next;
    });
  }
  function direction(value) {
    const airport = AIRPORTS[form.airport];
    setForm((v) => ({
      ...v,
      direction: value,
      pickupAddress:
        value === "FROM_AIRPORT" ? `Nhà ga đến, Sân bay ${airport}` : "",
      dropoffAddress:
        value === "TO_AIRPORT" ? `Nhà ga đi, Sân bay ${airport}` : "",
    }));
  }
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      const trip = await api(
        editId
          ? `/transfers/${editId}?version=${original.data.version}`
          : "/transfers",
        editId ? "PUT" : "POST",
        {
          ...form,
          pickupRegion: form.airport,
          rateVersion: rates.data.version,
        },
      );
      setSuccess(trip);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!rates.data || !loaded)
    return (
      <PortalLayout title={editId ? "Sửa yêu cầu đưa đón" : "Đặt xe sân bay"}>
        <Load state={!rates.data ? rates : original} />
      </PortalLayout>
    );
  if (editId && original.data.status !== "WAITING_DRIVER")
    return (
      <PortalLayout title="Sửa yêu cầu đưa đón">
        <Empty
          text="Chuyến đã thay đổi. Chỉ sửa yêu cầu đang tìm tài xế."
          link={`/transfers/${editId}`}
          label="Xem chuyến"
        />
      </PortalLayout>
    );
  return (
    <PortalLayout
      title={
        editId
          ? "Điều chỉnh hành trình của bạn."
          : "Từ cửa nhà đến cửa khởi hành."
      }
      eyebrow="AEROVA / ĐƯA ĐÓN SÂN BAY"
    >
      <Notice error={error} />
      {success ? (
        <section className="portal-panel transfer-success">
          <span>✓</span>
          <p className="portal-eyebrow">YÊU CẦU #{success.id}</p>
          <h2>
            {editId ? "Đã cập nhật yêu cầu." : "Đang tìm tài xế phù hợp."}
          </h2>
          <p>
            Tài xế trong khu vực {TRANSFER_REGIONS[success.pickupRegion]} sẽ
            nhận yêu cầu. Khi lên xe, tài xế bấm xác nhận đón khách; bạn không
            cần đọc mã.
          </p>
          <p>Chúng tôi sẽ gửi thông báo ngay khi tài xế nhận chuyến.</p>
          <div className="portal-actions">
            <Link className="portal-button" to={`/transfers/${success.id}`}>
              Theo dõi chuyến xe
            </Link>
            <Link to="/notifications">Xem thông báo ↗</Link>
          </div>
        </section>
      ) : (
        <form className="portal-form transfer-booking" onSubmit={submit}>
          <section className="portal-panel">
            <p className="portal-eyebrow">01 / LỘ TRÌNH</p>
            <div className="transfer-direction">
              <button
                type="button"
                className={form.direction === "TO_AIRPORT" ? "active" : ""}
                onClick={() => direction("TO_AIRPORT")}
              >
                Nhà → Sân bay
              </button>
              <button
                type="button"
                className={form.direction === "FROM_AIRPORT" ? "active" : ""}
                onClick={() => direction("FROM_AIRPORT")}
              >
                Sân bay → Điểm đến
              </button>
            </div>
            <div className="portal-form-grid">
              <label>
                Khu vực đón / sân bay
                <select
                  aria-label="Khu vực đón / sân bay"
                  value={form.airport}
                  onChange={(e) => change("airport", e.target.value)}
                >
                  {Object.entries(AIRPORTS).map(([v, l]) => (
                    <option key={v} value={v}>
                      {l}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                {form.direction === "TO_AIRPORT"
                  ? "Khu vực điểm đón"
                  : "Khu vực điểm trả"}
                <select
                  aria-label="Tuyến đưa đón"
                  value={form.routeId || ""}
                  onChange={(e) => change("routeId", e.target.value)}
                  required
                >
                  <option value="">Chọn khu vực trong {region?.name}</option>
                  {region?.routes.map((route) => (
                    <option key={route.id} value={route.id}>
                      {route.name} ↔ {region.airport} ·{" "}
                      {Number(route.distanceKm).toLocaleString("vi-VN")} km
                    </option>
                  ))}
                </select>
                <small>
                  Chọn đúng khu vực của địa chỉ. Chỉ phục vụ các tuyến trong
                  danh sách.
                </small>
              </label>
              <label>
                Mã chuyến bay{" "}
                {form.direction === "FROM_AIRPORT" && "(bắt buộc)"}
                <input
                  value={form.flightCode}
                  onChange={(e) => change("flightCode", e.target.value)}
                  required={form.direction === "FROM_AIRPORT"}
                  placeholder="Ví dụ: VN214"
                />
              </label>
              <label>
                Ngày đón
                <input
                  type="date"
                  value={form.pickupDate}
                  onChange={(e) => change("pickupDate", e.target.value)}
                  required
                />
              </label>
              <label>
                Giờ đón
                <input
                  type="time"
                  value={form.pickupTime}
                  onChange={(e) => change("pickupTime", e.target.value)}
                  required
                />
              </label>
            </div>
            <label>
              Điểm đón
              <input
                readOnly={form.direction === "FROM_AIRPORT"}
                value={form.pickupAddress}
                onChange={(e) => change("pickupAddress", e.target.value)}
                required
                maxLength="300"
                placeholder={`Số nhà, đường tại ${fare?.routeName || "khu vực đã chọn"}, ${region?.name || ""}`}
              />
            </label>
            <label>
              Điểm trả
              <input
                readOnly={form.direction === "TO_AIRPORT"}
                value={form.dropoffAddress}
                onChange={(e) => change("dropoffAddress", e.target.value)}
                required
                maxLength="300"
              />
            </label>
          </section>
          <section className="portal-panel">
            <p className="portal-eyebrow">02 / HÀNH KHÁCH & XE</p>
            <div className="portal-form-grid">
              <label>
                Số hành khách
                <input
                  type="number"
                  min="1"
                  max="14"
                  value={form.passengers}
                  onChange={(e) => change("passengers", Number(e.target.value))}
                  required
                />
              </label>
              <label>
                Loại xe
                <select
                  aria-label="Loại xe"
                  value={form.vehicleType}
                  onChange={(e) => change("vehicleType", e.target.value)}
                >
                  {Object.entries(VEHICLES).map(([v, l]) => (
                    <option key={v} value={v}>
                      {l}
                    </option>
                  ))}
                </select>
                <small>
                  Chỉ tài xế đăng ký đúng loại xe đã chọn mới có thể nhận yêu
                  cầu.
                </small>
              </label>
              <label>
                Vali lớn
                <input
                  type="number"
                  min="0"
                  max="20"
                  value={form.largeLuggage}
                  onChange={(e) =>
                    change("largeLuggage", Number(e.target.value))
                  }
                />
              </label>
              <label>
                Hành lý nhỏ
                <input
                  type="number"
                  min="0"
                  max="20"
                  value={form.smallLuggage}
                  onChange={(e) =>
                    change("smallLuggage", Number(e.target.value))
                  }
                />
              </label>
            </div>
            <label className="driver-consent">
              <input
                type="checkbox"
                checked={form.childSeat}
                onChange={(e) => change("childSeat", e.target.checked)}
              />{" "}
              Cần ghế trẻ em (+{currency(rates.data.childSeat)})
            </label>
          </section>
          <section className="portal-panel">
            <p className="portal-eyebrow">03 / LIÊN HỆ & XÁC NHẬN</p>
            <div className="portal-form-grid">
              {text("contactName", "Người liên hệ", form, setForm)}
              {text("contactPhone", "Số điện thoại", form, setForm, "tel")}
            </div>
            <label>
              Ghi chú cho tài xế
              <textarea
                rows="3"
                value={form.note}
                onChange={(e) => change("note", e.target.value)}
                maxLength="500"
                placeholder="Cổng đón, biển tên, hỗ trợ hành lý…"
              />
            </label>
            <div className="transfer-price">
              <span>Giá dự kiến</span>
              <strong>
                {fare ? currency(estimate) : "Chọn tuyến để xem giá"}
              </strong>
              {fare && <TransferFare fare={fare} />}
              <small>
                Giá được chốt khi gửi yêu cầu. Thanh toán sau khi hoàn thành
                chuyến.
              </small>
              <button
                type="button"
                className="portal-text-button"
                onClick={rates.reload}
              >
                Tải lại bảng giá
              </button>
            </div>
            <p className="portal-caption">
              Đặt trước ít nhất 2 giờ, theo giờ Việt Nam (UTC+7). Ghi rõ nhà ga,
              cổng đón trong địa chỉ. Phạm vi: nội thành ↔ sân bay đã chọn. Địa
              chỉ chi tiết và số điện thoại chỉ mở cho tài xế nhận chuyến.
            </p>
            <button className="portal-button" disabled={busy || !fare}>
              {busy
                ? "Đang lưu…"
                : editId
                  ? "Lưu thay đổi"
                  : "Xác nhận yêu cầu đưa đón"}{" "}
              →
            </button>
          </section>
        </form>
      )}
    </PortalLayout>
  );
}
function MyTransfers() {
  const path = useLocation().pathname;
  const detailId = /^\/transfers\/(\d+)$/.exec(path)?.[1];
  const state = useLoad(detailId ? `/transfers/${detailId}` : "/transfers");
  const [action, setAction] = useState(null),
    [error, setError] = useState(""),
    [success, setSuccess] = useState("");
  const [filter, setFilter] = useState(""),
    [date, setDate] = useState(""),
    [page, setPage] = useState(0);
  const allRows = state.data
    ? Array.isArray(state.data)
      ? state.data
      : [state.data]
    : [];
  const rows = allRows.filter(
    (t) =>
      detailId ||
      ((!filter || t.status === filter) && (!date || t.pickupDate === date)),
  );
  async function cancel({ reason }) {
    await api(`/transfers/${action.id}/cancel`, "PUT", {
      reason,
    });
    setAction(null);
    state.reload();
    setError("");
    setSuccess("Đã hủy chuyến.");
  }
  return (
    <PortalLayout
      title={
        detailId ? `Chi tiết chuyến #${detailId}` : "Những chuyến xe của bạn."
      }
      eyebrow="AEROVA / ĐƯA ĐÓN"
    >
      <div className="portal-section-title">
        <p>Theo dõi hành trình · giờ Việt Nam (UTC+7).</p>
        <Link className="portal-button" to="/transfers/new">
          Đặt xe mới +
        </Link>
      </div>
      {detailId && (
        <Link className="transfer-back" to="/transfers">
          ← Tất cả chuyến xe
        </Link>
      )}
      <Notice error={state.error || error} success={success} />
      {!detailId && (
        <section className="portal-panel portal-form">
          <div className="portal-filterbar">
            <label>
              Trạng thái chuyến
              <select
                value={filter}
                onChange={(e) => {
                  setFilter(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">Tất cả</option>
                {Object.entries(STATUS).map(([v, l]) => (
                  <option key={v} value={v}>
                    {l}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Ngày đón
              <input
                type="date"
                value={date}
                onChange={(e) => {
                  setDate(e.target.value);
                  setPage(0);
                }}
              />
            </label>
          </div>
          <p>{rows.length} chuyến phù hợp</p>
        </section>
      )}
      {!state.data ? (
        <Load state={state} />
      ) : !rows.length ? (
        <Empty
          text="Không có chuyến xe phù hợp."
          link="/transfers/new"
          label="Đặt chuyến đầu tiên"
        />
      ) : (
        <div className="transfer-list">
          {rows.slice(page * 8, page * 8 + 8).map((t) => (
            <TripCard
              key={t.id}
              trip={t}
              customer
              onCancel={(id) =>
                setAction({
                  id,
                  reason: true,
                  title: `Hủy chuyến #${id}`,
                })
              }
            />
          ))}
        </div>
      )}
      {rows.length > 8 && (
        <div className="portal-actions">
          <button
            className="portal-button"
            disabled={page === 0}
            onClick={() => setPage(page - 1)}
          >
            ← Trước
          </button>
          <span>
            {page + 1}/{Math.ceil(rows.length / 8)}
          </span>
          <button
            className="portal-button"
            disabled={(page + 1) * 8 >= rows.length}
            onClick={() => setPage(page + 1)}
          >
            Tiếp →
          </button>
        </div>
      )}
      <ActionDialog
        action={action}
        onClose={() => setAction(null)}
        onSubmit={cancel}
      />
    </PortalLayout>
  );
}
function DriverJobs() {
  const profile = useLoad("/driver/profile"),
    available = useLoad("/driver/opportunities"),
    jobs = useLoad("/driver/jobs");
  const [error, setError] = useState(""),
    [success, setSuccess] = useState(""),
    [busy, setBusy] = useState(false),
    [action, setAction] = useState(null);
  const [jobFilter, setJobFilter] = useState("ACTIVE");
  const [jobPage, setJobPage] = useState(1);
  const [showUnavailable, setShowUnavailable] = useState(false);
  const matching = available.data?.available || [];
  const blocked = available.data?.unavailable || [];
  const filteredJobs = filterDriverJobs(jobs.data || [], jobFilter);
  const pageCount = Math.max(1, Math.ceil(filteredJobs.length / 6));
  const currentPage = Math.min(jobPage, pageCount);
  const visibleJobs = filteredJobs.slice(
    (currentPage - 1) * 6,
    currentPage * 6,
  );
  function reload() {
    profile.reload();
    available.reload();
    jobs.reload();
  }
  async function ready(value) {
    setBusy(true);
    setError("");
    try {
      await api("/driver/ready", "PUT", {
        ready: value,
      });
      reload();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function accept(id) {
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      await api(`/driver/jobs/${id}/accept`, "POST");
      reload();
      setSuccess(`Đã nhận chuyến #${id}. Thông tin liên hệ đã được mở.`);
    } catch (e) {
      setError(e.message);
      available.reload();
    } finally {
      setBusy(false);
    }
  }
  async function update(values) {
    await api(`/driver/jobs/${action.id}/status`, "PUT", {
      status: action.next,
      ...values,
    });
    setAction(null);
    reload();
    setError("");
    setSuccess("Đã cập nhật trạng thái chuyến.");
  }
  function status(id, next) {
    setAction({
      id,
      next,
      boarding: next === "IN_PROGRESS",
      reason: next === "CANCELLED",
      title:
        next === "IN_PROGRESS"
          ? "Xác nhận đã đón đúng khách"
          : next === "CANCELLED"
            ? "Bàn giao lại chuyến"
            : `Chuyển sang: ${STATUS[next]}`,
    });
  }
  if (!profile.data)
    return (
      <PortalLayout title="Khu vực tài xế">
        <Load state={profile} />
      </PortalLayout>
    );
  if (!profile.data.registered)
    return (
      <PortalLayout title="Khu vực tài xế">
        <Empty
          text="Bạn cần đăng ký và được quản trị viên duyệt trước khi nhận chuyến."
          link="/driver/register"
          label="Đăng ký làm tài xế"
        />
      </PortalLayout>
    );
  const approved = profile.data.status === "APPROVED";
  return (
    <PortalLayout
      title="Mỗi điểm đón, một lời hẹn."
      eyebrow="KHÔNG GIAN TÀI XẾ AEROVA"
    >
      <Notice
        error={error || profile.error || jobs.error || available.error}
        success={success}
      />
      <section className="portal-panel driver-console">
        <div>
          <span
            className={`portal-chip driver-${profile.data.status.toLowerCase()}`}
          >
            {DRIVER_STATUS[profile.data.status]}
          </span>
          <h2>
            {profile.data.vehicleBrand} {profile.data.vehicleModel}
          </h2>
          <p>
            {profile.data.plateNumber} · {vehicleNames[profile.data.vehicleType]} ·{" "}
            {TRANSFER_REGIONS[profile.data.serviceArea]} · tối đa{" "}
            {profile.data.passengerCapacity} khách
          </p>
          <Link to="/driver/register">Xem hồ sơ ↗</Link>
          <DriverStats stats={profile.data.stats} />
          <Link to="/driver/dashboard">
            Xem doanh thu tháng, nhật ký và đánh giá →
          </Link>
        </div>
        {approved && (
          <button
            disabled={busy}
            className={`ready-toggle ${profile.data.ready ? "active" : ""}`}
            onClick={() => ready(!profile.data.ready)}
          >
            <i />
            {profile.data.ready ? "Sẵn sàng nhận chuyến" : "Đang tạm nghỉ"}
          </button>
        )}
      </section>
      {!approved && (
        <p className="portal-alert">
          Bạn chưa thể nhận hoặc cập nhật chuyến.{" "}
          {profile.data.reason || "Vui lòng chờ quản trị viên duyệt hồ sơ."}
        </p>
      )}
      <div className="driver-section-heading">
        <h2 className="portal-list-title">
          Chuyến đang mở phù hợp ({matching.length})
        </h2>
        <button type="button" className="portal-text-button" onClick={reload}>
          Làm mới danh sách
        </button>
      </div>
      <p className="portal-caption">
        Vùng {TRANSFER_REGIONS[profile.data.serviceArea]} · Xe{" "}
        {vehicleNames[profile.data.vehicleType]} · Cần đúng loại xe, đủ chỗ/hành lý và không
        trùng lịch trong 3 giờ. Tự cập nhật mỗi 15 giây.
      </p>
      {available.data?.message && (
        <p className="portal-alert">{available.data.message}</p>
      )}
      {!available.data ? (
        <Load state={available} />
      ) : matching.length === 0 ? (
        <p className="portal-caption">
          {blocked.length
            ? `Có ${blocked.length} yêu cầu trong vùng nhưng chưa thể nhận. Xem lý do bên dưới.`
            : "Chưa có yêu cầu đang chờ trong vùng của bạn. Đơn đã có tài xế, đã hủy hoặc do chính bạn đặt không nằm trong danh sách này."}
        </p>
      ) : (
        <div className="transfer-list">
          {matching.map((t) => (
            <TripCard
              key={t.id}
              trip={t}
              available
              busy={busy}
              onAccept={accept}
            />
          ))}
        </div>
      )}
      {blocked.length > 0 && (
        <section className="driver-unavailable">
          <button
            type="button"
            className="driver-unavailable-toggle"
            aria-expanded={showUnavailable}
            aria-controls="driver-unavailable-list"
            onClick={() => setShowUnavailable((v) => !v)}
          >
            Cùng khu vực nhưng chưa thể nhận ({blocked.length}){" "}
            {showUnavailable ? "−" : "+"}
          </button>
          {!showUnavailable && (
            <p className="portal-caption">
              {[...new Set(blocked.flatMap((t) => t.unavailableReasons))].join(
                " ",
              )}
            </p>
          )}
          {showUnavailable && (
            <div id="driver-unavailable-list" className="transfer-list">
              {blocked.map((t) => (
                <TripCard
                  key={t.id}
                  trip={t}
                  available
                  busy
                  onAccept={accept}
                />
              ))}
            </div>
          )}
        </section>
      )}
      <h2 className="portal-list-title">Chuyến của tôi</h2>
      <div
        className="driver-status-filters"
        role="group"
        aria-label="Lọc chuyến của tôi"
      >
        {DRIVER_JOB_FILTERS.map(([value, label]) => (
          <button
            key={value}
            type="button"
            aria-pressed={jobFilter === value}
            onClick={() => {
              setJobFilter(value);
              setJobPage(1);
            }}
          >
            {label}{" "}
            <span>{filterDriverJobs(jobs.data || [], value).length}</span>
          </button>
        ))}
      </div>
      {!jobs.data ? (
        <Load state={jobs} />
      ) : filteredJobs.length === 0 ? (
        <p className="portal-caption" role="status">
          Không có chuyến trong nhóm{" "}
          {DRIVER_JOB_FILTERS.find(([value]) => value === jobFilter)?.[1]}.
        </p>
      ) : (
        <>
          <p className="portal-caption" role="status">
            {filteredJobs.length} chuyến · Trang {currentPage}/{pageCount}
          </p>
          <div className="transfer-list" data-testid="driver-filtered-jobs">
            {visibleJobs.map((t) => (
              <TripCard
                key={t.id}
                trip={t}
                driver
                busy={busy || !approved || t.needsAttention}
                onStatus={status}
              />
            ))}
          </div>
          {pageCount > 1 && (
            <nav
              className="driver-job-pagination"
              aria-label="Phân trang chuyến của tôi"
            >
              <button
                type="button"
                disabled={currentPage === 1}
                onClick={() => setJobPage(currentPage - 1)}
              >
                ← Trước
              </button>
              <span>
                {currentPage} / {pageCount}
              </span>
              <button
                type="button"
                disabled={currentPage === pageCount}
                onClick={() => setJobPage(currentPage + 1)}
              >
                Tiếp →
              </button>
            </nav>
          )}
        </>
      )}
      <ActionDialog
        action={action}
        onClose={() => setAction(null)}
        onSubmit={update}
      />
    </PortalLayout>
  );
}
function ActionDialog({ action, onClose, onSubmit }) {
  const ref = useRef(null),
    [reason, setReason] = useState(""),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  useEffect(() => {
    if (action) {
      setReason("");
      setError("");
      ref.current?.showModal();
    } else ref.current?.close();
  }, [action]);
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      await onSubmit({
        reason,
      });
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <dialog
      ref={ref}
      className="portal-dialog transfer-action-dialog"
      onCancel={(e) => {
        if (busy) e.preventDefault();
        else onClose();
      }}
    >
      <form className="portal-form" onSubmit={submit}>
        <h2>{action?.title}</h2>
        <Notice error={error} />
        {action?.boarding && (
          <p>
            Xác nhận khách đã lên đúng xe và bạn bắt đầu chuyến đi. Khách không
            cần cung cấp mã.
          </p>
        )}
        {action?.reason && (
          <label>
            Lý do
            <textarea
              minLength={5}
              maxLength={500}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              required
              rows={3}
            />
          </label>
        )}
        <div className="portal-actions">
          <button className="portal-button" disabled={busy}>
            {busy ? "Đang xử lý…" : "Xác nhận"}
          </button>
          <button
            type="button"
            className="portal-text-button"
            onClick={onClose}
            disabled={busy}
          >
            Quay lại
          </button>
        </div>
      </form>
    </dialog>
  );
}
function useLoad(path, poll = true) {
  const [data, setData] = useState(null),
    [error, setError] = useState(""),
    [rev, setRev] = useState(0);
  useEffect(() => {
    if (!path) return;
    let live = true,
      loading = false;
    async function refresh() {
      if (loading) return;
      loading = true;
      try {
        const v = await api(path);
        if (live) {
          setData(v);
          setError("");
        }
      } catch (e) {
        if (live) setError(e.message);
      } finally {
        loading = false;
      }
    }
    refresh();
    const timer = poll
      ? setInterval(() => {
          if (!document.hidden) refresh();
        }, 15000)
      : null;
    const focus = () => {
      if (poll) refresh();
    };
    window.addEventListener("focus", focus);
    return () => {
      live = false;
      clearInterval(timer);
      window.removeEventListener("focus", focus);
    };
  }, [path, rev, poll]);
  return {
    data,
    error,
    reload: () => setRev((v) => v + 1),
  };
}
function Load({ state }) {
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
function Empty({ text, link, label }) {
  return (
    <div className="portal-panel portal-empty">
      <span>↗</span>
      <h2>{text}</h2>
      {link && (
        <Link className="portal-button" to={link}>
          {label}
        </Link>
      )}
    </div>
  );
}
function TripCard({
  trip,
  customer,
  available,
  driver,
  onCancel,
  onAccept,
  onStatus,
  busy = false,
}) {
  const next = {
    ACCEPTED: "EN_ROUTE",
    EN_ROUTE: "ARRIVED",
    ARRIVED: "IN_PROGRESS",
    IN_PROGRESS: "COMPLETED",
  }[trip.status];
  const action = {
    EN_ROUTE: "Bắt đầu đến điểm đón",
    ARRIVED: "Thông báo đã đến",
    IN_PROGRESS: "Khách đã lên xe",
    COMPLETED: "Hoàn thành chuyến",
  }[next];
  return (
    <article className="portal-panel transfer-card" data-trip-id={trip.id}>
      <div className="transfer-card-head">
        <span className={`portal-chip trip-${trip.status.toLowerCase()}`}>
          {STATUS[trip.status]}
        </span>
        <span className="transfer-card-art"><strong>#{trip.id}</strong><TravelSticker kind="car" vehicle={trip.vehicleType} size={70}/></span>
      </div>
      <h2>
        {trip.direction === "TO_AIRPORT" ? "Đến sân bay" : "Từ sân bay"}{" "}
        {trip.airport}
      </h2>
      <p className="transfer-when">
        {trip.pickupDate} · {String(trip.pickupTime).slice(0, 5)}
      </p>
      <TransferProgress status={trip.status} />
      <div className="transfer-route">
        <span>●</span>
        <p>{available ? trip.pickupArea : trip.pickupAddress}</p>
        <span>◆</span>
        <p>{available ? trip.dropoffArea : trip.dropoffAddress}</p>
      </div>
      <div className="transfer-meta">
        <span>{VEHICLES[trip.vehicleType]}</span>
        <span>{trip.passengers} khách</span>
        <span>
          {trip.largeLuggage} vali lớn · {trip.smallLuggage} hành lý nhỏ
        </span>
        {trip.childSeat && <span>Ghế trẻ em</span>}
        {trip.flightCode && <span>{trip.flightCode}</span>}
      </div>
      <div className="transfer-total">
        <span>Giá chuyến</span>
        <strong>{currency(trip.price)}</strong>
      </div>
      <p className="portal-caption">
        Khu vực đón: {TRANSFER_REGIONS[trip.pickupRegion] || trip.airport}
      </p>
      <TransferFare fare={trip.fare} />
      {trip.flightSnapshot && <p className="portal-caption">Gắn với {trip.flightSnapshot.pnr || `vé #${trip.bookingId}`} · {trip.flightSnapshot.code} · {trip.flightSnapshot.origin} → {trip.flightSnapshot.destination}</p>}
      {trip.needsAttention && (
        <p className="portal-alert">
          {trip.flightWarning || "Tài xế cần được xác nhận lại. Admin đang xử lý; chưa có xe thay thế."}
        </p>
      )}

      {trip.driver && (
        <div className="driver-public">
          <img src={trip.driver.profilePhoto} alt="Ảnh tài xế" />
          <div>
            <b>{trip.driver.name}</b>
            <small>CCCD {trip.driver.citizenIdMasked}</small>
            <span>
              {trip.driver.phone} · {trip.driver.vehicleColor}{" "}
              {trip.driver.vehicleBrand} {trip.driver.vehicleModel}
            </span>
            <strong>Biển số {trip.driver.plateNumber}</strong>
          </div>
          <TravelSticker kind="driver" size={67} className="transfer-driver-sticker" />
        </div>
      )}
      {(driver || customer) && (
        <div className="transfer-contact">
          <b>
            Liên hệ khách: {trip.contactName} · {trip.contactPhone}
          </b>
          <p>{trip.note || "Không có ghi chú."}</p>
          <a
            href={`https://www.google.com/maps/dir/?api=1&origin=${encodeURIComponent(trip.pickupAddress)}&destination=${encodeURIComponent(trip.dropoffAddress)}&travelmode=driving`}
            target="_blank"
            rel="noopener noreferrer"
          >
            Mở lộ trình trên bản đồ ↗
          </a>
        </div>
      )}
      {trip.cancelReason && (
        <p className="portal-alert">Lý do gần nhất: {trip.cancelReason}</p>
      )}
      {(customer || driver) && trip.status === "COMPLETED" && (
        <TransferFeedback trip={trip} customer={customer} />
      )}
      {available && trip.unavailableReasons?.length > 0 && (
        <div className="driver-mismatch" role="note">
          <strong>Chưa thể nhận chuyến</strong>
          <ul>
            {trip.unavailableReasons.map((reason) => (
              <li key={reason}>{reason}</li>
            ))}
          </ul>
        </div>
      )}
      <div className="portal-actions">
        {customer && <Link to={`/transfers/${trip.id}`}>Chi tiết ↗</Link>}
        {customer && trip.status === "WAITING_DRIVER" && (
          <Link to={`/transfers/${trip.id}/edit`}>Sửa yêu cầu</Link>
        )}
        {available && (
          <button
            className="portal-button"
            disabled={busy || trip.canAccept === false}
            onClick={() => onAccept(trip.id)}
          >
            {trip.canAccept === false ? "Chưa đủ điều kiện" : "Nhận chuyến"}
          </button>
        )}
        {driver && next && (
          <button
            className="portal-button"
            disabled={busy}
            onClick={() => onStatus(trip.id, next, next === "IN_PROGRESS")}
          >
            {action}
          </button>
        )}
        {driver &&
          ["ACCEPTED", "EN_ROUTE", "ARRIVED"].includes(trip.status) && (
            <button
              className="portal-text-button"
              disabled={busy}
              onClick={() => onStatus(trip.id, "CANCELLED")}
            >
              Không thể thực hiện
            </button>
          )}
        {customer && ["WAITING_DRIVER", "ACCEPTED"].includes(trip.status) && (
          <button
            className="portal-text-button"
            onClick={() => onCancel(trip.id)}
          >
            Hủy yêu cầu
          </button>
        )}
      </div>
    </article>
  );
}
