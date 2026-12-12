import { useEffect, useRef, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { Link, useLocation } from "react-router-dom";
import PortalLayout, { Loading, Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { api } from "../../../shared/services/auth.js";
import { currency } from "../../../shared/data/holidays.js";
import { dateTime } from "../../../shared/data/commerce.js";
import { TransferFare } from "../../../shared/features/transfers/TransferFare.jsx";
import { useCinematicMotion } from "../../../shared/context/CinematicContext.jsx";
import TravelSticker from "../../../shared/components/illustrations/TravelSticker.jsx";
import { TransferHero, TransferJourney, TransferSent } from "../../components/transfers/TransferVisuals.jsx";
import "../../../shared/styles/flight-transfer.css";

const names = { SEDAN: "Xe con", SUV: "Xe gầm cao", MPV: "Xe đa dụng", VAN: "Xe chở khách" };
const steps = ["Điểm đón", "Ngày & giờ", "Chọn xe", "Xác nhận"];

/** Đặt xe liên kết vé: giao diện bốn bước; giờ đón, sức chứa và tiền luôn do backend xác định. */
export default function FlightTransferBooking({ legacyEditor }) {
  const location = useLocation(), enabled = useCinematicMotion();
  const params = new URLSearchParams(location.search);
  const editId = /^\/transfers\/(\d+)\/edit$/.exec(location.pathname)?.[1];
  const initialized = useRef(false), formNode = useRef(null), heading = useRef(null);
  const [source, setSource] = useState(null), [original, setOriginal] = useState(null);
  const [error, setError] = useState(""), [previewError, setPreviewError] = useState("");
  const [preview, setPreview] = useState(null), [busy, setBusy] = useState(false), [success, setSuccess] = useState(null);
  const [revision, setRevision] = useState(0), [step, setStep] = useState(0);
  const [form, setForm] = useState({ bookingId: params.get("bookingId") || "", direction: params.get("direction") === "FROM_AIRPORT" ? "FROM_AIRPORT" : "TO_AIRPORT", routeId: "", address: "", largeLuggage: 1, smallLuggage: 1, vehicleType: null, childSeat: false, contactName: "", contactPhone: "", note: "" });
  // Nạp vé đã thanh toán, bảng giá và đơn cũ; không ghi đè phần đang nhập khi tải lại.
  useEffect(() => {
    let live = true;
    Promise.all([api("/transfers/flight-tickets"), api("/transfers/rates"), editId ? api(`/transfers/${editId}`) : Promise.resolve(null)])
      .then(([tickets, rates, trip]) => {
        if (!live) return;
        setSource({ tickets, rates }); setOriginal(trip); setError("");
        if (!initialized.current && trip?.bookingId) setForm({ bookingId: String(trip.bookingId), direction: trip.direction, routeId: trip.routeId, address: trip.direction === "TO_AIRPORT" ? trip.pickupAddress : trip.dropoffAddress, largeLuggage: trip.largeLuggage, smallLuggage: trip.smallLuggage, vehicleType: trip.vehicleType, childSeat: trip.childSeat, contactName: trip.contactName, contactPhone: trip.contactPhone, note: trip.note });
        else if (!initialized.current && !trip) setForm(v => {
          const t = tickets.find(t => String(t.bookingId) === v.bookingId);
          return t ? { ...v, contactName: t.contactName || "", contactPhone: t.contactPhone || "" } : v;
        });
        initialized.current = true;
      }).catch(e => live && setError(e.message));
    return () => { live = false; };
  }, [editId, revision]);
  const ticket = source?.tickets.find(t => String(t.bookingId) === String(form.bookingId));
  const airport = ticket?.[form.direction === "TO_AIRPORT" ? "origin" : "destination"];
  const region = source?.rates.regions.find(r => r.code === airport);
  const route = region?.routes.find(r => r.id === form.routeId);
  const signature = JSON.stringify(form);
  // Debounce 250 ms; chữ ký gồm toàn bộ form để phản hồi cũ không mở nút xác nhận cho dữ liệu mới.
  useEffect(() => {
    let live = true;
    setPreviewError("");
    if (!form.bookingId || !form.routeId || !ticket || !region) { setPreview(null); return; }
    const timer = setTimeout(() => {
      api("/transfers/from-flight/preview", "POST", { ...JSON.parse(signature), bookingId: Number(form.bookingId) })
        .then(data => live && setPreview({ ...data, signature }))
        .catch(e => { if (live) { setPreview(null); setPreviewError(e.message); } });
    }, 250);
    return () => { live = false; clearTimeout(timer); };
  }, [signature, ticket, region]);
  const ready = preview?.signature === signature;
  function change(key, value) {
    setError("");
    setForm(v => {
      const next = { ...v, [key]: value };
      if (["largeLuggage", "smallLuggage", "childSeat"].includes(key)) next.vehicleType = null;
      if (["bookingId", "direction"].includes(key)) { next.routeId = ""; next.address = ""; next.vehicleType = null; }
      if (key === "bookingId") {
        const t = source.tickets.find(t => String(t.bookingId) === value);
        next.contactName = t?.contactName || ""; next.contactPhone = t?.contactPhone || "";
      }
      return next;
    });
  }
  const locationValid = !!(ticket && region && route && form.address.trim());
  function move(next) {
    if (busy) return;
    setStep(next); setError("");
    document.querySelector(".transfer-wizard")?.scrollIntoView({ block: "start", behavior: enabled ? "smooth" : "instant" });
  }
  function advance() {
    if (!formNode.current?.reportValidity()) return;
    if (!locationValid) { setError("Chọn vé, khu vực và nhập địa chỉ chi tiết trước khi tiếp tục."); return; }
    if (step > 0 && !ready) { setError(previewError || "Đợi hệ thống cập nhật giờ đón và báo giá rồi tiếp tục."); return; }
    move(Math.min(3, step + 1));
  }
  // Enter ở bước đầu chỉ chuyển bước. POST/PUT chỉ chạy tại bước xác nhận và có báo giá khớp form.
  async function submit(e) {
    e.preventDefault();
    if (step < 3) { advance(); return; }
    if (!ready || busy || !locationValid) return;
    setBusy(true); setError("");
    try {
      const trip = await api(editId ? `/transfers/${editId}/from-flight?version=${original.version}` : "/transfers/from-flight", editId ? "PUT" : "POST", { ...form, bookingId: Number(form.bookingId), vehicleType: preview.recommendation.selectedVehicle, rateVersion: preview.rateVersion, flightVersion: preview.flightVersion, flightId: preview.ticket.flightId });
      setSuccess(trip); window.dispatchEvent(new Event("notifications-change"));
    } catch(e) { setError(e.message); setPreview(null); }
    finally { setBusy(false); }
  }
  if (original && !original.bookingId) return legacyEditor;
  const usable = !!(source?.tickets.length && (!editId || original?.status === "WAITING_DRIVER"));
  return <PortalLayout title="Đặt xe sân bay" hero={<TransferHero airport={airport} edit={!!editId} />}>
    {!source ? <><Notice error={error}/><section className="portal-panel">{error ? <button className="portal-button" onClick={() => setRevision(v => v+1)}>Thử lại</button> : <Loading />}</section></> : success ?
      <><TransferSent trip={success} edit={!!editId}/><Link className="portal-button" to={`/transfers/${success.id}`}>Theo dõi chuyến xe →</Link></> : editId && original?.status !== "WAITING_DRIVER" ?
      <section className="portal-panel"><h2>Chỉ sửa chuyến đang chờ tài xế.</h2><Link to={`/transfers/${editId}`}>Về chi tiết chuyến</Link></section> : !source.tickets.length ?
      <section className="portal-panel transfer-studio-empty"><TravelSticker kind="suitcase" size={135}/><div><h2>Chuyến xe bắt đầu từ một tấm vé.</h2><p>Thanh toán vé máy bay để chọn chặng đưa đón. Vé đã hủy, hoàn tiền hoặc quá lịch bay không dùng để tạo yêu cầu mới.</p><Link className="portal-button" to="/my-trips">Xem vé đã đặt →</Link></div></section> : null}
    {usable && !success && <div className="transfer-studio-grid">
      <form ref={formNode} className="portal-form flight-transfer-form transfer-wizard" onSubmit={submit}>
        <nav className="transfer-wizard-steps" aria-label="Các bước đặt xe"><div className="transfer-wizard-track" aria-hidden="true"><i style={{ width: `${step / 3 * 100}%` }}/></div>{steps.map((label, i) => <button key={label} type="button" disabled={busy || i > step} aria-current={i === step ? "step" : undefined} aria-controls="transfer-active-step" onClick={() => move(i)} className={i < step ? "done" : ""}><i>{i < step ? "✓" : `0${i+1}`}</i><span>{label}</span></button>)}</nav>
        <Notice error={error || previewError}/>
        <AnimatePresence mode="wait" initial={false}>
          <motion.section id="transfer-active-step" className="portal-panel transfer-step-panel" key={step} initial={enabled ? { opacity: 0, y: 14 } : false} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: enabled ? -8 : 0 }} transition={{ duration: enabled ? .25 : 0 }} aria-labelledby="transfer-step-heading" onAnimationComplete={() => { if (step > 0) heading.current?.focus({ preventScroll: true }); }}>
            <fieldset disabled={busy}>
              <div className="transfer-step-heading"><div><p className="portal-eyebrow">CHƯƠNG {String(step+1).padStart(2,"0")} / HÀNH TRÌNH ĐƯA ĐÓN</p><h2 ref={heading} id="transfer-step-heading" tabIndex={-1}>{["Mình đón bạn ở đâu?", "Vừa kịp một chuyến bay.", "Một chiếc xe vừa đủ.", "Sẵn sàng cho hành trình."][step]}</h2></div><TravelSticker kind={["camera","suitcase","car","ticket"][step]} size={82}/></div>
              {step === 0 && <>
                <div className="transfer-direction">{[["TO_AIRPORT","Nhà → Sân bay"],["FROM_AIRPORT","Sân bay → Điểm đến"]].map(([v,l]) => <button key={v} type="button" aria-pressed={form.direction===v} className={form.direction===v?"active":""} onClick={() => change("direction",v)}>{l}</button>)}</div>
                <label>Vé máy bay đã đặt<select aria-label="Vé máy bay đã đặt" required value={form.bookingId} onChange={e => change("bookingId",e.target.value)}><option value="">Chọn chặng bay đã thanh toán</option>{source.tickets.map(t => <option key={t.bookingId} value={t.bookingId}>{t.pnr || `Vé #${t.bookingId}`} · {t.code} · {t.origin} → {t.destination} · {dateTime(t.departure)} · {t.passengers} khách</option>)}</select></label>
                <small className="portal-caption">Chọn đúng chặng bay đã thanh toán. Số khách và sân bay được lấy từ vé.</small>
                {form.bookingId && !ticket && <p className="portal-alert">Vé liên kết không còn khả dụng. Chọn vé khác hoặc hủy yêu cầu xe cũ.</p>}
                {ticket && !region && <p className="portal-alert">Sân bay {airport} chưa nằm trong vùng phục vụ.</p>}
                {ticket && region && <><div className="flight-transfer-ticket"><div><small>Chuyến bay</small><strong>{ticket.code} · {ticket.origin} → {ticket.destination}</strong></div><div><small>Khởi hành</small><strong>{dateTime(ticket.departure)}</strong></div><div><small>Khách trên vé</small><strong>{ticket.passengers} khách</strong></div></div><div className="portal-form-grid"><label>{form.direction==="TO_AIRPORT"?"Khu vực điểm đón":"Khu vực điểm đến"}<select aria-label="Tuyến đưa đón" required value={form.routeId} onChange={e => change("routeId",e.target.value)}><option value="">Chọn khu vực tại {region.name}</option>{region.routes.map(r => <option value={r.id} key={r.id}>{r.name} · {r.distanceKm} km</option>)}</select></label><label>{form.direction==="TO_AIRPORT"?"Địa chỉ đón chi tiết":"Địa chỉ điểm đến"}<input aria-label={form.direction==="TO_AIRPORT"?"Địa chỉ đón chi tiết":"Địa chỉ điểm đến"} required maxLength={300} value={form.address} placeholder="Số nhà, đường, khách sạn…" onChange={e => change("address",e.target.value)} /></label></div></>}
              </>}
              {step === 1 && <>
                <div className="transfer-studio-clock"><span className="transfer-clock-face" aria-hidden="true"><i/><b/></span><div><small>GIỜ ĐÓN / GIỜ VIỆT NAM</small><h3>{ready ? dateTime(preview.flightSnapshot.pickupAt) : "Đang tính giờ đón…"}</h3><p>{form.direction==="TO_AIRPORT" ? "Thời gian đến sân bay đã tính cả làm thủ tục và di chuyển." : "Giờ đón được tính sau hạ cánh để bạn lấy hành lý."}</p></div></div>
                {ready && <p className="portal-caption">{form.direction==="TO_AIRPORT" ? `120 phút làm thủ tục + khoảng ${preview.flightSnapshot.travelMinutes} phút di chuyển, gồm thời gian đệm.` : "Đón sau giờ hạ cánh 45 phút."} Thời gian theo tuyến mẫu; liên hệ tài xế nếu cần điều chỉnh.</p>}
                <h3>Hành lý đi cùng bạn</h3><div className="portal-form-grid">{[["largeLuggage","Vali lớn"],["smallLuggage","Hành lý nhỏ"]].map(([key,label]) => <label key={key}>{label}<input aria-label={label} type="number" min={0} max={20} required value={form[key]} onChange={e => change(key,Number(e.target.value))} /></label>)}</div>
                <label className="transfer-child-seat"><input type="checkbox" checked={form.childSeat} onChange={e => change("childSeat",e.target.checked)} /><span><strong>Cần ghế trẻ em</strong><small>Được cộng vào báo giá khi chọn.</small></span></label>
              </>}
              {step === 2 && <>
                <p>Gợi ý theo {ticket?.passengers} khách và {form.largeLuggage * 2 + form.smallLuggage} đơn vị hành lý.</p>
                {preview?.recommendation && <><div className="flight-transfer-vehicles transfer-studio-vehicles" role="radiogroup" aria-label="Loại xe đưa đón">{preview.recommendation.options.map(o => <label key={o.vehicleType} className={(form.vehicleType || preview.recommendation.selectedVehicle)===o.vehicleType?"selected":""}><TravelSticker kind="car" vehicle={o.vehicleType} size={116}/><div><input type="radio" name="vehicle" aria-label={names[o.vehicleType]} value={o.vehicleType} checked={(form.vehicleType || preview.recommendation.selectedVehicle)===o.vehicleType} onChange={() => change("vehicleType",o.vehicleType)}/><strong>{names[o.vehicleType]} {o.vehicleType===preview.recommendation.recommendedVehicle && <span>Đề xuất</span>}</strong></div><small>Tối đa {o.passengerCapacity} khách · {o.luggageUnits} đơn vị hành lý</small><b>{currency(o.total)}</b></label>)}</div>{ready && <TransferFare fare={preview.fare}/>}<p className="portal-caption">{preview.recommendation.reason} Tài xế nhận chuyến phải có xe thực tế đủ sức chứa.</p></>}
              </>}
              {step === 3 && <>
                <p>Kiểm tra liên hệ và hành trình trước khi gửi yêu cầu tìm tài xế.</p><div className="portal-form-grid"><label>Người liên hệ<input aria-label="Người liên hệ" required maxLength={80} value={form.contactName} onChange={e=>change("contactName",e.target.value)}/></label><label>Số điện thoại<input aria-label="Số điện thoại" type="tel" required pattern="[+0-9 ()-]{8,20}" maxLength={20} value={form.contactPhone} onChange={e=>change("contactPhone",e.target.value)}/></label></div><label>Ghi chú cho tài xế<textarea aria-label="Ghi chú cho tài xế" rows={3} maxLength={500} value={form.note} onChange={e=>change("note",e.target.value)} placeholder="Cổng đón, tên khách sạn, hỗ trợ hành lý…" /></label>
                {ready && <div className="transfer-studio-confirm"><div><small>GIỜ ĐÓN</small><strong>{dateTime(preview.flightSnapshot.pickupAt)}</strong></div><div><small>XE / HÀNH KHÁCH</small><strong>{preview.recommendation.selectedVehicle} · {ticket.passengers} khách</strong></div><div><small>TỔNG TIỀN</small><strong>{currency(preview.fare.total)}</strong></div></div>}
                <p className="portal-caption">Đặt trước giờ đón ít nhất 2 giờ. Nếu lịch bay thay đổi, cần xác nhận lại yêu cầu xe. Thanh toán sau khi hoàn thành chuyến.</p>
              </>}
            </fieldset>
            {form.routeId && !ready && !previewError && <p className="transfer-quote-pending" role="status"><i/>Đang cập nhật giờ đón và báo giá…</p>}
            <div className="transfer-step-actions">{step > 0 && <button type="button" className="portal-button portal-button-light" disabled={busy} onClick={() => move(step-1)}>← Quay lại</button>}{step < 3 ? <button type="button" className="portal-button" disabled={busy || (step > 0 && !ready)} onClick={advance}>Tiếp tục: {steps[step+1].toLowerCase()} →</button> : <button className="portal-button" disabled={busy || !ready}>{busy ? "Đang gửi yêu cầu…" : editId ? "Lưu thay đổi" : "Xác nhận yêu cầu đưa đón"} →</button>}</div>
            <button type="button" className="portal-text-button transfer-refresh" disabled={busy} onClick={() => { setPreview(null); setRevision(v=>v+1); }}>Tải lại vé và bảng giá</button>
          </motion.section>
        </AnimatePresence>
      </form>
      <TransferJourney form={form} ticket={ticket} region={region} preview={preview} ready={ready} step={step}/>
    </div>}
  </PortalLayout>;
}
