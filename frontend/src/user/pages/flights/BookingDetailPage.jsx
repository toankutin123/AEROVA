import PortalLayout from "../../../shared/layouts/PortalLayout.jsx";
import "../../../shared/styles/booking-v2.css";
import { BookingV2Detail } from "../../../shared/features/booking/BookingDetail.jsx";
export function BookingDetailPage() {
  return (
    <PortalLayout title="Chi tiết hành trình của bạn.">
      <BookingV2Detail />
    </PortalLayout>
  );
}
