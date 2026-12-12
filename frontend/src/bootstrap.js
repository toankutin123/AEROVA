// Tách việc tải ứng dụng để bắt được lỗi thiếu JS/CSS sau khi cập nhật bản build.
// Màn hình này hoạt động ngay cả khi React chưa tải được; không tự reload thành vòng lặp.
import("./main.jsx").catch((error) => {
  console.error("[AEROVA] Không tải được ứng dụng", error);
  const root = document.getElementById("root");
  if (!root) return;
  const panel = document.createElement("section");
  panel.className = "app-boot-panel";
  panel.setAttribute("role", "alert");
  const title = document.createElement("h1");
  title.textContent = "Chưa tải được giao diện AEROVA.";
  const note = document.createElement("p");
  note.textContent = "Có thể bản cập nhật chưa tải đủ. Nhấn Ctrl + F5 để tải lại; nếu vẫn lỗi, kiểm tra nội dung bên dưới.";
  const retry = document.createElement("button");
  retry.textContent = "Tải lại trang";
  retry.onclick = () => window.location.reload();
  const details = document.createElement("details"), summary = document.createElement("summary"), message = document.createElement("pre");
  summary.textContent = "Xem nội dung lỗi";
  message.textContent = String(error?.message || "Không tải được tệp giao diện.");
  details.append(summary, message);
  panel.append(title, note, retry, details);
  root.replaceChildren(panel);
});
