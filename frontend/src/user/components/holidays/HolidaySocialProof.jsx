import "../../styles/holiday-social.css";

export default function HolidaySocialProof({ social, compact = false }) {
  const rating = Number(social?.rating || 0);
  const reviews = Number(social?.reviewCount || 0);
  const travelers = Number(social?.travelers || 0);
  return (
    <div className={`holiday-social ${compact ? "holiday-social-compact" : ""}`}>
      <span className="holiday-social-rating" aria-label={reviews ? `Đánh giá trung bình ${rating} trên 5 từ ${reviews} lượt` : "Chưa có đánh giá"}>
        <b aria-hidden="true">★</b> {reviews ? `${rating.toFixed(1)}/5 · ${reviews} đánh giá` : "Chưa có đánh giá"}
      </span>
      <span>{travelers} khách đã đi</span>
    </div>
  );
}
