# Quy ước EventTix

- Dùng Java 17, Gradle Wrapper trong backend, Spring Data JPA, MySQL 8 và React/Vite hiện có. Controller nhận tham số, service kiểm tra nghiệp vụ, repository truy vấn dữ liệu. React gọi API qua src/api/ordersApi.js.
- Đặt tên mới bằng tiếng Anh. Giữ cấu trúc JSON hiện có. Trả {"error":"..."} với 400 cho đầu vào sai, 404 cho đơn không tồn tại, 409 cho xung đột nghiệp vụ.
- Dùng getToday() từ EVENTTIX_TODAY. Không đổi ngày cấu hình. Đọc giá, ngày và sức chứa từ sự kiện, không gắn logic với ID mẫu. Tiền tính bằng VND nguyên.
- Ghi đơn và lịch sử trong cùng giao dịch. Kiểm tra ca bị từ chối bằng cách đọc lại đơn. Tải lại giao diện để kiểm tra dữ liệu còn trong MySQL.
- Giữ nguyên database/init.sql và sample-agent.diff. Không đưa .env, build, .gradle, node_modules, dist vào Git. Kiểm tra git diff --cached --stat trước mỗi commit.
- Kiểm tra từng nhóm bằng API và giao diện, ghi đầu vào và kết quả thực tế vào submission.md. Kết thúc bằng gradlew.bat test, npm run build và git status.
