import { currency } from "../../data/holidays.js";
export function TransferFare({ fare }) {
  if (!fare)
    return (
      <p className="portal-caption">
        Đơn cũ: giữ giá đã chốt, chưa có dữ liệu quãng đường.
      </p>
    );
  return (
    <div className="transfer-fare-details">
      <p>
        <strong>
          {fare.routeName} · {Number(fare.distanceKm).toLocaleString("vi-VN")}{" "}
          km
        </strong>
      </p>
      <p>
        {Number(fare.distanceKm).toLocaleString("vi-VN")} km ×{" "}
        {currency(fare.perKm)}/km = {currency(fare.distanceFare)}
      </p>
      <p>Phụ phí sân bay: {currency(fare.airportFee)}</p>
      {fare.childSeatFee > 0 && (
        <p>Ghế trẻ em: {currency(fare.childSeatFee)}</p>
      )}
      {fare.luggageFee > 0 && (
        <p>Trên 4 vali lớn: {currency(fare.luggageFee)}</p>
      )}
      <small>Quãng đường theo tuyến mẫu, chưa đo từ bản đồ thực tế.</small>
    </div>
  );
}
