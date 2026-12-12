import credits from "../../../shared/data/holidayPhotoCredits.json";

/** Ghi nguồn và giấy phép ngay cạnh ảnh địa danh thật đang được xem. */
export default function HolidayPhotoCredit({ image }) {
  const photo = credits.find(item => item.image === image);
  if (!photo) return null;
  return <p className="holiday-photo-credit">Ảnh: <a href={photo.source} target="_blank" rel="noreferrer">{photo.author}</a> · <a href={photo.licenseUrl || photo.source} target="_blank" rel="noreferrer">{photo.license}</a> · Wikimedia Commons</p>;
}
