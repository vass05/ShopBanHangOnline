# Đặt hàng và thanh toán ngày 25/12/2026

Nhánh `fix/checkout-order-lifecycle` xuất phát từ `origin/main` tại `6b180ff`.

## Hợp đồng và triển khai

- Phát hành đồng bộ frontend và backend. Sau khi xem báo giá, client gửi `quoteId` nhận từ `POST /api/v1/orders/quote` cùng yêu cầu `POST /api/v1/orders/checkout-batch`. Thiếu mã trả 400. Server khóa SKU và tính lại dữ liệu từng shop. Nếu dữ liệu báo giá thay đổi, trả 409 trước khi trừ kho. Giao diện tải báo giá mới và chờ người mua xác nhận lại.
- Gửi lại cùng yêu cầu và `Idempotency-Key` sẽ trả lại các đơn đã tạo. API cũ `/orders/checkout` áp phí tiêu chuẩn 30.000 đồng và chỉ nhận COD hoặc VNPAY. API này vẫn nhận địa chỉ dạng văn bản, thiếu xác nhận báo giá và khóa chống đặt trùng. Dùng checkout-batch cho tích hợp mới.
- Kiểm tra seller đang hoạt động khi báo giá và khi tạo đơn. Khi seller bị khóa, cần admin xử lý riêng những đơn đã tạo trước đó.
- Kiểm tra các cột nullable mới do Hibernate update quản lý trên môi trường hiện tại. Bảng `orders` thêm `shipping_method`, `voucher_receipt_id` và chỉ mục theo phương thức, hạn thanh toán. Bảng `checkout_receipts` thêm `voucher_id`, `voucher_orders_remaining`. Không tự điền ngược dữ liệu cho đơn cũ.

## Xử lý giao dịch

- Cơ sở dữ liệu giữ `payment_expires_at` theo giờ Việt Nam. API trả ISO 8601 có offset. Máy chủ quyết định `canCancel` và `canPay`. Đơn VNPAY mới có hạn 15 phút tính từ lúc đặt. Không tạo URL thứ hai khi đang chờ xác nhận. Thử lại sau lỗi vẫn giữ hạn ban đầu.
- Tác vụ `app.order-expiry.enabled` mặc định bật. `app.order-expiry.delay-ms` mặc định 30000. Mỗi lượt lấy tối đa 100 đơn VNPAY quá hạn còn ở bước chờ hoặc đã xác nhận. Sau khi khóa bản ghi, chỉ hủy nếu chưa trả tiền. IPN thành công đến sau hủy vẫn được ghi nhận để đối soát và không mở lại đơn. Chưa tự động hoàn tiền.
- Hoàn kho và cập nhật cache theo cùng quy trình hủy. Mỗi lần checkout có một lượt voucher. Khóa biên nhận để đếm các đơn áp dụng còn lại. Hủy hết mới trả lượt. Trả hàng sau giao chưa hoàn voucher.
- Admin vào `/dashboard` để xem đơn COD đã giao chưa đối soát. Nhập đủ số tiền và mã chứng từ riêng cho từng đơn. API `GET /api/v1/admin/cod` và `POST /api/v1/admin/cod/{code}` giới hạn quyền admin. Lưu giao dịch, mã admin và trạng thái thanh toán trong cùng giao dịch cơ sở dữ liệu. Gửi lại đúng chứng từ của đơn đã ghi nhận sẽ không thu lần hai. Đây là bước xác nhận thủ công, chưa kết nối hãng vận chuyển.
- `/dashboard` chuyển seller đến gian hàng, người mua đến đơn mua. Màn thử token đã được gỡ.

## Phạm vi tiếp theo

1. Chỉnh sửa, tạm nghỉ, trang shop công khai, địa chỉ lấy hàng, upload ảnh sản phẩm, lịch sử và cảnh báo kho.
2. Quản trị shop, danh mục, sản phẩm, đơn hàng, voucher và Flash Sale. Báo cáo doanh thu, phí sàn và thống kê cho seller.
3. Vận đơn, tracking, xác nhận nhận hàng, khiếu nại, đổi trả, hoàn tiền, thanh toán gộp, đối soát tự động và chi trả cho seller.
4. Đánh giá sau mua, chat, yêu thích, theo dõi, kho voucher cá nhân và trung tâm thông báo.
5. Nghiệm thu dịch vụ thật, sao lưu và khôi phục, migration, giám sát hàng đợi và triển khai HTTPS.

## Kiểm thử

Chrome đã qua 30/30 ca trên cụm Docker tích hợp riêng với MySQL, Redis, RabbitMQ và Mailpit. Các ca mới kiểm tra khách xác nhận lại giá sau khi seller sửa SKU, trình duyệt Tokyo không cho thanh toán trùng và tự thấy đơn hết hạn được hoàn kho, admin đối soát COD rồi khách đọc được trạng thái đã trả tiền. VNPAY dùng callback kiểm thử, không phát sinh giao dịch thật.

Maven với JVM UTC đã qua 230 bài, loại riêng `MySqlSchemaIntegrationTest` vì bài này tự cập nhật schema của cơ sở dữ liệu chính tại cổng 3307. TypeScript, 55 bài kiểm thử frontend và bản build Vite đã qua.
