import AssistantSession from "../../shared/features/ai/AssistantWorkspace.jsx";
import { useAuth } from "../../shared/context/AuthContext.jsx";
import { HolidayOrders } from "../../shared/features/holidays/HolidayOrders.jsx";
import { Link, useLocation } from "react-router-dom";
import PortalLayout from "../../shared/layouts/PortalLayout.jsx";
import { DriversAdmin } from "../features/driver/DriversAdmin.jsx";
import { TransfersAdmin } from "../features/transfers/TransfersAdmin.jsx";
import { AnalyticsDashboard } from "../features/analytics/AnalyticsDashboard.jsx";
import { PaymentsAdmin } from "../features/payment/PaymentsAdmin.jsx";
import { ReviewsAdmin } from "../features/review/ReviewsAdmin.jsx";
import { BookingV2List } from "../../shared/features/booking/BookingList.jsx";
import { BookingV2Detail } from "../../shared/features/booking/BookingDetail.jsx";
import { DriverDashboardContent } from "../../shared/features/driver/DriverDashboardContent.jsx";
import { FlightOperations } from "../features/flights/FlightOperations.jsx";
import { FlightImpacts } from "../../shared/features/flights/FlightImpacts.jsx";
import { Users } from "../features/account/UsersAdmin.jsx";
import { HolidayEditor } from "../features/holidays/HolidaysAdmin.jsx";
import { HolidaysAdmin } from "../features/holidays/HolidaysAdmin.jsx";
import { VouchersAdmin } from "../features/promotion/VouchersAdmin.jsx";
export default function AdminPage() {
  const location = useLocation();
  const { user } = useAuth();
  const section = location.pathname.split("/")[2] || "overview";
  const detailId = location.pathname.split("/")[3];
  const editor = section === "holidays" && location.pathname.split("/")[3];
  return (
    <PortalLayout
      admin
      title={
        section === "drivers"
          ? "Những tài xế cùng AEROVA."
          : section === "transfers"
            ? "Mọi điểm đón, trong một góc nhìn."
            : section === "users"
              ? "Những người cùng AEROVA."
              : editor
                ? editor === "new"
                  ? "Tạo một kỳ nghỉ mới."
                  : "Chăm chút từng kỳ nghỉ."
                : section === "holidays"
                  ? "Bộ sưu tập kỳ nghỉ."
                  : "Một góc nhìn, mọi hành trình."
      }
    >
      {section === "assistant" ? (
        <AssistantSession key={user.id} admin />
      ) : section === "holiday-orders" ? (
        <HolidayOrders admin embedded />
      ) : section === "vouchers" ? (
        <VouchersAdmin />
      ) : section === "overview" ? (
        <AnalyticsDashboard />
      ) : section === "flights" ? (
        <FlightOperations id={detailId} />
      ) : section === "flight-impacts" ? (
        <FlightImpacts admin />
      ) : section === "bookings" ? (
        detailId ? (
          <BookingV2Detail admin orderId={detailId} />
        ) : (
          <BookingV2List admin />
        )
      ) : section === "payments" ? (
        <PaymentsAdmin />
      ) : section === "reviews" ? (
        <ReviewsAdmin />
      ) : section === "users" ? (
        <Users />
      ) : section === "drivers" ? (
        detailId ? (
          <DriverDashboardContent driverId={detailId} />
        ) : (
          <DriversAdmin />
        )
      ) : section === "transfers" ? (
        <TransfersAdmin />
      ) : section === "holidays" ? (
        editor ? (
          <HolidayEditor id={editor} />
        ) : (
          <HolidaysAdmin />
        )
      ) : (
        <div className="portal-panel">
          <h2>Không tìm thấy trang quản trị.</h2>
          <Link to="/admin">Về tổng quan</Link>
        </div>
      )}
    </PortalLayout>
  );
}
