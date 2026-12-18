# Kế hoạch thực hiện

1. Kiểm tra commit starter-kit, môi trường Java, Node, MySQL và dữ liệu gốc. Chạy trên bản dữ liệu thử riêng để giữ nguyên dữ liệu đang dùng.
2. Sửa phân trang, lọc loại vé và huỷ từ service đến React. Đối chiếu trang 5 và 6 với size 5, số trang sai, VIP kết hợp PAID, huỷ trước 3 và 2 ngày, ID không có. Kiểm tra bảng và trạng thái sau tải lại.
3. Thêm bảng lịch sử qua JPA, giao dịch thêm vé và giao diện. Thử 1, 2, 4 vé, vừa đủ và vượt sức chứa, lần thứ ba, ngày hiện tại và số sai. Đọc lại lịch sử, so sánh phí và số lượng.
4. Thêm thanh toán, ngoại lệ hoàn tiền và báo cáo. Thử không mã, TIX10 thường và chạm trần, sai mã, một vé, sai trạng thái, huỷ sau đổi giờ. Đối chiếu tổng tiền theo ngày với MySQL và thử ngày sai.
5. Kiểm tra lại tạo đơn, lọc, tải lại và Console. Chạy Gradle test và Vite build. Đối chiếu ba lỗi trong sample-agent.diff với dữ liệu mẫu. Ghi kết quả chạy vào phiếu, rà git log, git diff --stat và git status.
