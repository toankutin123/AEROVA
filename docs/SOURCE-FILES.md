# Danh mục source sau khi chia cấu trúc

## Frontend

Gốc: `frontend/src`

| Thư mục | File |
|---|---|
| `admin/components` | `TransferAdminUI.jsx` |
| `admin/features/account` | `UsersAdmin.jsx` |
| `admin/features/analytics` | `AnalyticsDashboard.jsx`, `Overview.jsx` |
| `admin/features/driver` | `DriversAdmin.jsx` |
| `admin/features/flights` | `FlightOperations.jsx` |
| `admin/features/holidays` | `HolidaysAdmin.jsx` |
| `admin/features/payment` | `PaymentsAdmin.jsx` |
| `admin/features/review` | `ReviewsAdmin.jsx` |
| `admin/features/transfers` | `TransfersAdmin.jsx` |
| `admin/hooks` | `useAdminData.jsx` |
| `admin/pages` | `AdminPage.jsx` |
| `app` | `App.jsx` |
| `.` | `main.jsx` |
| `shared/auth` | `RouteGuards.jsx` |
| `shared/components` | `AccountMenu.jsx`, `Icon.jsx` |
| `shared/components/commerce` | `CommerceUI.jsx` |
| `shared/context` | `AuthContext.jsx` |
| `shared/data` | `commerce.js`, `holidayFilters.js`, `holidays.js`, `transfers.js` |
| `shared/features/booking` | `BookingDetail.jsx`, `BookingHistory.jsx`, `BookingList.jsx`, `bookingHelpers.jsx` |
| `shared/features/driver` | `DriverDashboardContent.jsx` |
| `shared/features/flights` | `FlightImpacts.jsx`, `flightHelpers.jsx` |
| `shared/features/holidays` | `HolidayOrders.jsx`, `OrderSummary.jsx` |
| `shared/features/notification` | `DailyNotifications.jsx` |
| `shared/features/payment` | `PaymentBox.jsx` |
| `shared/features/transfers` | `TransferFeedback.jsx`, `TransferFare.jsx` |
| `shared/hooks` | `useCatalog.js`, `useCommerce.js` |
| `shared/layouts` | `AuthLayout.jsx`, `PortalLayout.jsx` |
| `shared/services` | `auth.js`, `weather.js` |
| `shared/styles` | `booking-v2.css`, `commerce.css`, `flight-operations.css`, `portal.css`, `styles.css` |
| `user/components/flights` | `FlightExperience.jsx` |
| `user/components/home` | `AirplaneScene.jsx`, `DestinationWindow.jsx`, `LocalWeather.jsx` |
| `user/hooks` | `useLocalWeather.js` |
| `user/pages/account` | `MemberPage.jsx` |
| `user/pages/auth` | `AuthPage.jsx` |
| `user/pages/driver` | `DriverDashboard.jsx` |
| `user/pages/flights` | `BookingDetailPage.jsx`, `FlightBookingPage.jsx`, `LegacyFlightsPage.jsx`, `TicketCheckPage.jsx` |
| `user/pages/holidays` | `HolidayCheckout.jsx`, `HolidaysPage.jsx` |
| `user/pages/home` | `HomePage.jsx` |
| `user/pages/transfers` | `TransferPage.jsx` |
| `user/styles` | `auth.css`, `destination-window.css`, `flight-experience.css`, `holidays.css`, `home.css`, `weather.css` |

## Backend

Gốc: `backend/src/main/java/com/airline`

| Thư mục | File |
|---|---|
| `.` | `AirlineApplication.java` |
| `config/booking` | `BookingExpiry.java` |
| `config/security` | `SecurityConfig.java` |
| `config/seed` | `CommerceDemoData.java`, `DemoData.java`, `V2DemoData.java` |
| `controller/account` | `AccountController.java` |
| `controller/analytics` | `AnalyticsController.java` |
| `controller/auth` | `AuthController.java` |
| `controller/booking` | `BookingV2Controller.java`, `LegacyBookingController.java` |
| `controller/common` | `ApiErrors.java` |
| `controller/driver` | `DriverController.java`, `DriverInsightsController.java` |
| `controller/flight` | `FlightOpsController.java`, `FlightSearchController.java` |
| `controller/holidays` | `HolidayController.java`, `HolidayOrderController.java` |
| `controller/notification` | `NotificationController.java` |
| `controller/payment` | `PaymentController.java` |
| `controller/review` | `ReviewController.java` |
| `controller/transfer` | `TransferController.java` |
| `dto/account` | `AccountDtos.java` |
| `dto/auth` | `AuthDtos.java` |
| `dto/booking` | `BookingDemoDtos.java`, `BookingV2Dtos.java`, `LegacyBookingDtos.java` |
| `dto/flight` | `FlightOpsDtos.java` |
| `dto/holidays` | `HolidayDtos.java`, `HolidayOrderDtos.java` |
| `dto/payment` | `PaymentDtos.java` |
| `dto/review` | `ReviewDtos.java` |
| `dto/transfer` | `TransferDtos.java` |
| `entity/account` | `Account.java` |
| `repository/account` | `AccountRepository.java` |
| `repository/common` | `SqlQueryRepository.java` |
| `repository/notification` | `NotificationRepository.java` |
| `service/account` | `AccountService.java` |
| `service/analytics` | `AnalyticsService.java` |
| `service/auth` | `AuthRateLimiter.java`, `AuthService.java`, `ResetPasswordService.java` |
| `service/booking` | `BookingV2Service.java`, `FlightTicketService.java`, `LegacyBookingService.java` |
| `service/common` | `CommerceSupport.java` |
| `service/driver` | `DriverInsightsService.java` |
| `service/flight` | `FlightOpsService.java`, `FlightSearchService.java`, `SeatInventory.java` |
| `service/holidays` | `HolidayOrderService.java`, `HolidayService.java` |
| `service/notification` | `NotificationService.java` |
| `service/payment` | `PaymentService.java` |
| `service/review` | `ReviewService.java` |
| `service/security` | `DocumentCrypto.java` |
| `service/transfer` | `TransferService.java`, `TransferRoutes.java` |

## Backend tests

Gốc: `backend/src/test/java/com/airline`

| Thư mục | File |
|---|---|
| `account` | `RoleFlowTest.java` |
| `auth` | `AuthFlowTest.java` |
| `booking` | `BookingV2FlowTest.java` |
| `flight` | `FlightOpsFlowTest.java` |
| `holidays` | `HolidayPaymentTest.java` |
| `payment` | `CommerceFlowTest.java` |
| `transfer` | `TransferFlowTest.java` |


Bổ sung kiểm thử frontend: `frontend/tests/driver-jobs.test.mjs` (bộ lọc trạng thái, thứ tự lịch sử và không thay đổi dữ liệu gốc).
