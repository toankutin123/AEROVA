const questions = [
  "Tài xế có thu nhập cao nhất tháng này là ai? Nêu số chuyến đã thanh toán.",
  "Phân tích xu hướng phát triển của web: doanh thu, đơn mới, khách mua lại và các điểm cần cải thiện.",
  "Tuyến bay nào bán chạy nhất? Ghi rõ từ đâu đến đâu và các tuyến đồng hạng.",
  "Tài xế nào bị đánh giá kém? Phân biệt chưa có đánh giá với điểm thấp.",
  "Khách hàng nào có thực chi cao nhất? Gợi ý nhóm nên cân nhắc ưu đãi.",
  "Combo nào bán chạy? Doanh thu và tiền hoàn thay đổi thế nào?",
  "Phân tích doanh thu và tiền hoàn so với kỳ trước. Không suy đoán lý do khi thiếu dữ liệu.",
  "Có hồ sơ tài xế, chuyến xe hoặc phản hồi đổi chuyến nào đang chờ xử lý?",
];
/** Câu hỏi nhanh chỉ điền nội dung; admin kiểm tra và chủ động gửi để dùng lượt AI. */
export default function AdminAiTools({ disabled, onQuestion }) {
  return <details className="ai-admin-tools"><summary>Câu hỏi thường dùng · thu nhập, xu hướng, tuyến bay, vận hành</summary><div>{questions.map(q => <button type="button" key={q} disabled={disabled} onClick={() => onQuestion(q)}>{q} ↗</button>)}</div><small>Có thể hỏi “tháng 9 đi”, “tháng trước”, “quý 3 năm 2026” để tiếp tục chủ đề; kỳ trong câu hỏi được ưu tiên và bộ chọn ngày sẽ cập nhật.</small></details>;
}
