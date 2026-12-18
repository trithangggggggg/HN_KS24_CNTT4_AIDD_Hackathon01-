# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 11
- **Họ và tên:** Nguyễn Trí Thắng
- **Lớp:** HN_KS24_CNTT4
- **Link repository GitHub:** https://github.com/trithangggggggg/HN_KS24_CNTT4_AIDD_Hackathon01-.git
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** OpenJDK 17.0.20.1, Node.js 24.16.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về hoàn vé khi sự kiện đổi giờ (mục 4.3):

```text
Quy ước dự án: AGENTS.md
Đặc tả: specification.md, mục 4.3.1 “Hoàn vé khi đổi giờ”
Kế hoạch và cách kiểm từng bước: implementation-plan.md
Ba tài liệu được lưu ở commit 523f597 trước khi sửa mã.
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Phân trang, lọc loại vé, huỷ đơn)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: trang cuối với `size=5`, `page=0`, loại vé sai, huỷ đơn còn dưới 3 ngày, huỷ đơn không tồn tại).

```text
Dùng Node.js fetch gọi http://127.0.0.1:8080 theo các yêu cầu ghi dưới đây.
MySQL 8.0.46 chạy riêng trên cổng 33361 với database/init.sql gốc.
Chạy liên tiếp mục 2, 3, 4, giữ nguyên dữ liệu giữa các mục. TODAY = 2026-12-19.
Sau mã HTTP là các trường trích từ JSON. Danh sách ghi [page, totalPages, totalItems, id các đơn].
Huỷ đơn ghi [id, status].
```

```text
GET /api/orders?page=5&size=5  → 200 [5,5,22,[21,22]]
GET /api/orders?page=6&size=5  → 200 [6,5,22,[]]
GET /api/orders?size=10  → 200 [1,3,22,[1,2,3,4,5,6,7,8,9,10]]
GET /api/orders?ticketType=VIP&status=PAID  → 200 [1,1,4,[10,14,15,17]]
GET /api/orders?page=0  → 400 {"error":"page must be a positive integer"}
GET /api/orders?size=51  → 400 {"error":"size must be between 1 and 50"}
GET /api/orders?size=0  → 400 {"error":"size must be a positive integer"}
GET /api/orders?page=1.2  → 400 {"error":"page must be a positive integer"}
GET /api/orders?size=x  → 400 {"error":"size must be a positive integer"}
GET /api/orders?ticketType=vip  → 400 {"error":"ticketType must be STANDARD or VIP"}
POST /api/orders/1/cancel  → 200 [1,"CANCELLED"]
POST /api/orders/1/cancel  → 409 {"error":"Chỉ huỷ đơn chờ thanh toán trước sự kiện ít nhất 3 ngày"}
POST /api/orders/5/cancel  → 409 {"error":"Chỉ huỷ đơn chờ thanh toán trước sự kiện ít nhất 3 ngày"}
POST /api/orders/10/cancel  → 409 {"error":"Chỉ huỷ đơn chờ thanh toán trước sự kiện ít nhất 3 ngày"}
POST /api/orders/99999/cancel  → 404 {"error":"Order not found"}
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Thêm vé và lịch sử)

Ghi các ca: thêm 1–2 vé, thêm từ 3 vé, vượt sức chứa, vừa đủ sức chứa, thêm vé lần 3, số vé thêm sai, sự kiện diễn ra hôm nay, xem lịch sử.

```text
Gửi POST với JSON như từng dòng, sau đó GET chi tiết #7 và #8.
Kết quả thêm vé ghi [fee, quantity, addCount, addedFee, số dòng history].
GET ghi toàn bộ history. Thử vượt sức chứa #8 trước khi thêm vừa đủ.
```

```text
POST /api/orders/7/add-tickets {"addedTickets":2} → 200 [1000000,8,1,1000000,1]
POST /api/orders/7/add-tickets {"addedTickets":4} → 200 [1850000,12,2,2850000,2]
POST /api/orders/7/add-tickets {"addedTickets":1} → 409 {"error":"Đơn đã thêm vé hai lần"}
POST /api/orders/8/add-tickets {"addedTickets":2} → 409 {"error":"Không đủ chỗ cho loại vé VIP"}
POST /api/orders/8/add-tickets {"addedTickets":1} → 200 [1200000,4,1,1200000,1]
POST /api/orders/9/add-tickets {"addedTickets":1} → 409 {"error":"Đơn đã thêm vé hai lần"}
POST /api/orders/13/add-tickets {"addedTickets":1} → 409 {"error":"Chỉ thêm vé trước ngày sự kiện"}
POST /api/orders/11/add-tickets {"addedTickets":2} → 409 {"error":"Chỉ thêm vé trước ngày sự kiện"}
POST /api/orders/1/add-tickets {"addedTickets":1} → 409 {"error":"Chỉ thêm vé vào đơn chờ thanh toán"}
POST /api/orders/10/add-tickets {"addedTickets":1} → 409 {"error":"Chỉ thêm vé vào đơn chờ thanh toán"}
POST /api/orders/99999/add-tickets {"addedTickets":1} → 404 {"error":"Order not found"}
POST /api/orders/2/add-tickets {"addedTickets":0} → 400 {"error":"Số vé thêm phải là số nguyên từ 1 đến 6"}
POST /api/orders/2/add-tickets {"addedTickets":7} → 400 {"error":"Số vé thêm phải là số nguyên từ 1 đến 6"}
POST /api/orders/2/add-tickets {"addedTickets":1.5} → 400 {"error":"Số vé thêm phải là số nguyên từ 1 đến 6"}
POST /api/orders/2/add-tickets {} → 400 {"error":"Số vé thêm phải là số nguyên từ 1 đến 6"}
GET /api/orders/7  → 200 [{"id":1,"orderId":7,"oldQuantity":6,"newQuantity":8,"addedTickets":2,"fee":1000000,"createdAt":"2026-12-19"},{"id":2,"orderId":7,"oldQuantity":8,"newQuantity":12,"addedTickets":4,"fee":1850000,"createdAt":"2026-12-19"}]
GET /api/orders/8  → 200 [{"id":3,"orderId":8,"oldQuantity":3,"newQuantity":4,"addedTickets":1,"fee":1200000,"createdAt":"2026-12-19"}]
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Thanh toán và báo cáo)

Ghi các ca: thanh toán không mã, dùng `TIX10`, giảm chạm mức tối đa, mã sai, `TIX10` cho đơn 1 vé, thanh toán đơn đã huỷ, huỷ đơn của sự kiện đổi giờ (theo quyết định của bạn), báo cáo một khoảng ngày, báo cáo sai tham số.

```text
Đọc báo cáo từ 14 đến 16/12 trước và sau khi huỷ #3. Thanh toán #7 sau hai lần thêm vé ở mục 3.
POST pay ghi [status, discount, finalAmount, paidDate]. Huỷ #3 ghi [status, refundAmount].
Trên Chrome, thêm 1 vé #4, tải lại, xem lịch sử, thanh toán TIX10 rồi huỷ.
Chọn báo cáo ngày 19/12, tạo đơn STANDARD 1 vé cho Nguyễn Trí Thắng ở sự kiện 1,
tải lại, chọn size 5 và đến trang 5. Sau đó thử giữ và giải phóng 4 chỗ VIP của sự kiện 1.
```

```text
GET /api/orders/report?from=2026-12-14&to=2026-12-16  → 200 {"paidOrders":3,"discountRate":67,"revenue":3860000,"discountedOrders":2}
POST /api/orders/2/pay  → 200 ["PAID",0,1400000,"2026-12-19"]
POST /api/orders/20/pay {"discountCode":"TIX10"} → 200 ["PAID",80000,720000,"2026-12-19"]
POST /api/orders/7/pay {"discountCode":"TIX10"} → 200 ["PAID",150000,5700000,"2026-12-19"]
POST /api/orders/4/pay {"discountCode":"tix10"} → 400 {"error":"Chỉ chấp nhận TIX10 cho đơn từ 2 vé"}
POST /api/orders/13/pay {"discountCode":"TIX10"} → 400 {"error":"Chỉ chấp nhận TIX10 cho đơn từ 2 vé"}
POST /api/orders/13/pay {"discountCode":""} → 200 ["PAID",0,350000,"2026-12-19"]
POST /api/orders/1/pay {"discountCode":""} → 409 {"error":"Đơn không chờ thanh toán hoặc sự kiện đã qua"}
POST /api/orders/2/pay {"discountCode":""} → 409 {"error":"Đơn không chờ thanh toán hoặc sự kiện đã qua"}
POST /api/orders/11/pay {"discountCode":""} → 409 {"error":"Đơn không chờ thanh toán hoặc sự kiện đã qua"}
POST /api/orders/99999/pay {"discountCode":""} → 404 {"error":"Order not found"}
POST /api/orders/2/add-tickets {"addedTickets":1} → 409 {"error":"Chỉ thêm vé vào đơn chờ thanh toán"}
POST /api/orders/2/cancel  → 409 {"error":"Chỉ huỷ đơn chờ thanh toán trước sự kiện ít nhất 3 ngày"}
POST /api/orders/3/cancel  → 200 ["CANCELLED",800000]
POST /api/orders/3/cancel  → 409 {"error":"Chỉ huỷ đơn chờ thanh toán trước sự kiện ít nhất 3 ngày"}
GET /api/orders/report?from=2026-12-14&to=2026-12-16  → 200 {"paidOrders":2,"discountRate":100,"revenue":3060000,"discountedOrders":2}
GET /api/orders/report?from=2026-12-15&to=2026-12-15  → 200 {"paidOrders":0,"discountRate":0,"revenue":0,"discountedOrders":0}
GET /api/orders/report?from=2026-12-19&to=2026-12-19  → 200 {"paidOrders":4,"discountRate":50,"revenue":8170000,"discountedOrders":2}
GET /api/orders/report?from=2026-12-15  → 400 {"error":"Ngày không hợp lệ, cần định dạng YYYY-MM-DD"}
GET /api/orders/report?from=2026-02-30&to=2026-12-19  → 400 {"error":"Ngày không hợp lệ, cần định dạng YYYY-MM-DD"}
GET /api/orders/report?from=2026-12-19&to=2026-12-15  → 400 {"error":"Ngày bắt đầu phải trước hoặc bằng ngày kết thúc"}

Chrome tại http://localhost:5173, không có lỗi Console trong lượt kiểm tra này
2026-12-19 · 3 → 4 vé (+1) · 900.000 VND
Đơn #4 đã thanh toán 3.450.000 VND, giảm 150.000 VND
Đã huỷ đơn #4, hoàn 3.450.000 VND
Đã thanh toán 4 đơn
Dùng mã 2 đơn
Tỷ lệ 50%
Doanh thu 8.170.000 VND
Đã tạo đơn #23
[ '21', '22', '23' ]

Kiểm tra bổ sung qua API
POST /api/orders {"eventId":1,"customerName":"Nguyễn Trí Thắng","ticketType":"VIP","quantity":4} → 201 [24,"PENDING"]
POST /api/orders {"eventId":1,"customerName":"Nguyễn Trí Thắng","ticketType":"VIP","quantity":1} → 409 {"error":"Not enough VIP seats left for this event"}
POST /api/orders/24/cancel  → 200 [24,"CANCELLED"]
POST /api/orders {"eventId":1,"customerName":"Nguyễn Trí Thắng","ticketType":"VIP","quantity":4} → 201 [25,"PENDING"]
GET /api/orders?ticketType=VIP&status=PAID&size=2&page=2  → 200 [2,3,6,[13,14]]
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `(int) Math.ceil(totalItems / size)` | GET `?page=5&size=5` trả 200 và #21, #22 nhưng totalPages là 4. Phép chia nguyên 22/5 đã bỏ phần dư nên giao diện dừng ở trang 4. | Chia số thực trước khi làm tròn lên bằng `(int) Math.ceil((double) totalItems / size)` để có 5 trang. |
| 2 | `orderRepository.findById(orderId).get()` | POST `/api/orders/99999/cancel` trả 500. Đơn không tồn tại khiến Optional rỗng và get() ném NoSuchElementException. | Dùng `orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"))` để trả 404. |
| 3 | `fee -= ticketPrice * ADDED_TICKET_DISCOUNT_PERCENT / 100` | Thêm 4 vé cho #7 trả phí 1.925.000 đồng. Chỉ một vé được giảm 75.000 đồng, trong khi vé thứ ba và thứ tư đều được giảm. | Tính riêng từng lần thêm với `min(n, 2) * price + max(0, n - 2) * discountedPrice`. Hai vé đủ giá và hai vé giá 425.000 đồng cho tổng 1.850.000 đồng. |

Kết quả trên lấy từ bản sao backend của commit 856b23c áp dụng sample-agent.diff, chạy ở cổng 18081 trên dữ liệu gốc. Tệp diff trong repository giữ nguyên.

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
Ghi tại commit 4886436 trước khi lưu phiếu này.

$ git log --oneline
4886436 fix: select available events dynamically and keep the latest filter results
d8e66be feat: process payments, refund rescheduled events and report paid sales
2492286 feat: add capacity-safe ticket additions and persistent order history
607602f fix: validate order pages, combine filters and cancel eligible orders
523f597 docs: define EventTix rules, refund policy and verification plan
856b23c first commit

$ git diff --stat 856b23c HEAD
 AGENTS.md                                          |   8 +
 .../eventtix/controller/TicketOrderController.java |  43 ++++-
 .../java/com/eventtix/model/TicketAddition.java    |  38 +++++
 .../com/eventtix/repository/EventRepository.java   |   8 +
 .../repository/TicketAdditionRepository.java       |   9 ++
 .../eventtix/repository/TicketOrderRepository.java |  11 ++
 .../com/eventtix/service/TicketOrderService.java   | 150 +++++++++++++++++-
 eventtix-orders/frontend/index.html                |   1 +
 eventtix-orders/frontend/src/App.jsx               | 176 +++++++++++++++++----
 eventtix-orders/frontend/src/api/ordersApi.js      |  20 ++-
 eventtix-orders/frontend/src/styles.css            |  17 +-
 implementation-plan.md                             |   7 +
 specification.md                                   |  21 +++
 13 files changed, 466 insertions(+), 43 deletions(-)

$ git status
On branch main
Your branch is ahead of 'origin/main' by 5 commits.
  (use "git push" to publish your local commits)

nothing to commit, working tree clean

$ npm run build (eventtix-orders/frontend)
> eventtix-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.46 kB │ gzip:  0.31 kB
dist/assets/index-DzY9CU7_.css    1.59 kB │ gzip:  0.71 kB
dist/assets/index-BBYHeV_E.js   151.44 kB │ gzip: 48.72 kB
✓ built in 783ms

Backend chạy bằng .\gradlew.bat bootRun --offline với JDK 17.
.\gradlew.bat test --offline
> Task :test NO-SOURCE
BUILD SUCCESSFUL in 11s
```

Các thay đổi gồm quy ước, đặc tả, kế hoạch, xử lý đơn vé và giao diện tương ứng. Không có sửa đổi ngoài phạm vi, dữ liệu gốc và sample-agent.diff được giữ nguyên.
