# AEROVA frontend

React + Vite + Three.js + React Router + Framer Motion.

Chạy `npm ci` và `npm run dev`, mở http://localhost:5173. Chạy backend ở cổng 8080 để sử dụng tài khoản. `npm run build` tạo bản production; `npm run preview` cũng chuyển tiếp `/api` tới backend khi thử tại máy.

Các trang mới nằm trong `src/pages`, trạng thái tài khoản trong `src/context/AuthContext.jsx`, API trong `src/services/auth.js`, kiểu dáng mới trong `src/auth.css`.

`AirplaneScene.jsx` luôn được giữ trên App khi đổi route. Props `sceneMode` và `weatherMode` đi qua ref, camera đổi góc nhẹ bằng nội suy; mô hình GLB không tải lại sau mỗi chuyển trang. Chuyển cảnh form nằm trong `App.jsx`.

Xem `../README.md` để biết toàn bộ hướng dẫn, luồng đặt lại mật khẩu và giới hạn hiện tại. Khi deploy riêng frontend, máy chủ phải fallback các route về `index.html` và proxy `/api` tới Spring Boot.
