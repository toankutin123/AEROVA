import PortalLayout from "../../../shared/layouts/PortalLayout.jsx";
import "../../../shared/styles/booking-v2.css";
import { DriverDashboardContent } from "../../../shared/features/driver/DriverDashboardContent.jsx";
export default function DriverDashboard() {
  return (
    <PortalLayout title="Góc nhìn của người cầm lái." eyebrow="TÀI XẾ AEROVA">
      <DriverDashboardContent />
    </PortalLayout>
  );
}
