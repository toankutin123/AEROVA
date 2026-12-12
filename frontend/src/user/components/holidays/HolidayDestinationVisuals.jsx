/** Tem trang trí dùng đúng mã sân bay và địa danh của combo. */
export function DestinationStamp({ pkg, className = "" }) {
  return <span className={`postcard-stamp ${className}`} aria-hidden="true"><small>AEROVA / KỲ NGHỈ</small><strong>{pkg.airport}</strong><span>{pkg.city}</span><i>KỲ NGHỈ TIẾP THEO</i></span>;
}

export function DestinationPhoto({ pkg, className = "", priority = false }) {
  return (
    <img
      className={className}
      key={pkg.image}
      src={pkg.image}
      alt={`Khung cảnh ${pkg.city}`}
      loading={priority ? "eager" : "lazy"}
      fetchPriority={priority ? "high" : "auto"}
      width="1800"
      height="1200"
      onError={(e) => {
        e.currentTarget.onerror = null;
        // Không thay địa danh bằng ảnh một vùng khác khi ảnh bị lỗi.
        e.currentTarget.hidden = true;
      }}
    />
  );
}
