import Icon from "../Icon.jsx";

const stages = [
  ["WAITING_DRIVER", "Chờ tài xế"], ["ACCEPTED", "Đã nhận"], ["EN_ROUTE", "Đang đến"],
  ["ARRIVED", "Đã đến"], ["IN_PROGRESS", "Đang đi"], ["COMPLETED", "Hoàn thành"],
];

/** Xe chuyển tới mốc trạng thái từ server. Đây là tiến trình đơn, không phải theo dõi GPS. */
export default function TransferProgress({ status }) {
  const index = stages.findIndex(([key]) => key === status);
  if (index < 0) return null;
  return <div className="cinema-transfer-progress" aria-label={`Tiến trình chuyến xe: ${stages[index][1]}`}>
    <div className="cinema-road" aria-hidden="true"><div className="cinema-road-progress" style={{ width: `${index * 20}%` }} /><span className="cinema-road-car" style={{ left: `${index * 20}%` }}><Icon name="car" size={22} /></span></div>
    <ol>{stages.map(([key, label], step) => <li key={key} className={step === index ? "current" : step < index ? "completed" : ""} aria-current={step === index ? "step" : undefined}><i aria-hidden="true">{step < index ? "✓" : step + 1}</i><span>{label}</span></li>)}</ol>
    <small>Cập nhật theo trạng thái chuyến · Không phải vị trí GPS</small>
  </div>;
}
