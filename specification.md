# Đặc tả EventTix

## 4.1 Danh sách và huỷ
GET /api/orders giữ thứ tự id tăng, lọc đồng thời status và ticketType (STANDARD hoặc VIP) trước khi đếm và phân trang. Bỏ qua tham số không gửi, mặc định page 1, size 10. Tham số trang phải là số nguyên dương, size tối đa 50. Sai lọc hoặc phân trang trả 400. totalPages làm tròn lên, bằng 0 khi không có đơn. Vượt trang trả 200 với orders rỗng và giữ page yêu cầu.
POST /api/orders/{id}/cancel chuyển PENDING sang CANCELLED khi còn ít nhất 3 ngày. Còn 2 ngày, đã huỷ hoặc đã trả tiền đều trả 409 trừ ngoại lệ dưới đây. Giữ bản ghi và giải phóng chỗ.

## 4.2 Thêm vé
POST /api/orders/{id}/add-tickets nhận addedTickets nguyên 1–6, thiếu hoặc sai trả 400. Chỉ PENDING trước ngày sự kiện, tối đa hai lần. Tổng quantity PENDING và PAID cùng sự kiện, cùng loại, kể cả đơn hiện tại, cộng số thêm được phép bằng sức chứa. Vượt giới hạn, sai trạng thái hoặc ngày trả 409 và giữ nguyên dữ liệu. Giới hạn tạo đơn 6 vé không áp dụng cho tổng sau khi thêm.
Mỗi lần, hai vé đầu đủ giá, từng vé tiếp theo trả 85% giá. Tính theo VND nguyên, bỏ phần lẻ của giá đã giảm mỗi vé. Giữ ticketAmount, tăng quantity, addCount và cộng fee vào addedFee. Ghi số trước, sau, số thêm, phí và ngày hệ thống vào MySQL. Trả order, fee, history. GET /api/orders/{id} trả đơn và lịch sử đã ghi theo thứ tự thêm. Không suy diễn ngày cho các lần thêm cũ thiếu bản ghi.

## 4.3 Thanh toán và báo cáo
POST /api/orders/{id}/pay chỉ nhận PENDING khi ngày sự kiện từ hôm nay trở đi. Trường hợp khác trả 409. Không gửi discountCode hoặc để trống thì giảm 0. TIX10 phân biệt hoa thường, yêu cầu quantity hiện tại từ 2, giảm 10% của ticketAmount + addedFee (bỏ phần lẻ), tối đa 150000 VND. Sai mã hoặc thiếu vé trả 400. Lưu mã, discount, finalAmount sau giảm, PAID và paidDate hôm nay. Trả order.
GET /api/orders/report?from=YYYY-MM-DD&to=YYYY-MM-DD tính cả hai đầu theo paidDate của đơn hiện còn PAID. Thiếu, sai ngày hoặc from > to trả 400. Đếm đơn, đếm discount > 0, tính phần trăm làm tròn gần nhất và tổng finalAmount. Khoảng rỗng cho bốn số 0.

### 4.3.1 Hoàn vé khi đổi giờ
Khách đã trả tiền có được huỷ khi ban tổ chức đổi giờ không?
Cho phép huỷ PAID nếu rescheduled và ngày diễn ra sau hôm nay, miễn mốc 3 ngày. Hoàn toàn bộ finalAmount vào refundAmount, giữ thông tin thanh toán và chuyển CANCELLED. Khách có thể không tham dự được do thay đổi từ ban tổ chức, kể cả khi được báo sát ngày. Từ ngày diễn ra, hệ thống không xác định được vé đã sử dụng nên từ chối.
Ca kiểm thử với dữ liệu gốc, huỷ đơn #3 trả 200, CANCELLED, refundAmount 800000, báo cáo ngày 15/12/2026 loại đơn này. Huỷ lại trả 409.

## Phạm vi
Mọi thao tác theo ID đơn không tồn tại trả 404. React có bộ lọc, thao tác từng đơn, xem lịch sử, nhập mã và chọn khoảng báo cáo. Giữ tạo đơn, lọc trạng thái và danh sách sự kiện. Không làm đăng nhập, quản trị sự kiện, cổng thanh toán hay chuyển tiền thật.
