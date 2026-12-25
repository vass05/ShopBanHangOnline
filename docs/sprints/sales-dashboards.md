# Sprint 3 · Dashboard seller và admin

## Sử dụng

- Mở Tổng quan bán hàng từ menu tài khoản seller hoặc trang quản lý shop, sản phẩm và đơn bán. Admin mở Tổng quan toàn sàn. Cả hai dùng `/dashboard`. Người mua được chuyển sang đơn mua.
- Chọn 7, 30 hoặc 90 ngày, gồm hôm nay theo giờ Việt Nam. Chuyển biểu đồ giữa số đơn và số tiền, chọn cột để đọc giá trị hoặc mở bảng từng ngày.
- Seller có thể mở danh sách chờ xác nhận, SKU sắp hết, đơn đã giao chưa thanh toán và từng nhóm đơn đã thu tiền bị hủy hoặc trả. Admin có thêm số người mua, người bán, shop và phần đối soát COD. Ghi nhận COD thành công sẽ tải lại báo cáo.

## Phạm vi và cách tính

- GET `/api/v1/dashboard?days=7` mặc định 7 ngày. Backend đọc vai trò và trạng thái tài khoản trong cơ sở dữ liệu. Seller chỉ đọc shop đang hoạt động của mình, kể cả khi tạm nghỉ. Admin xem toàn sàn. Người mua nhận 403.
- Báo cáo theo ngày tạo đơn. Số đơn và phân bố trạng thái gồm cả đơn hủy và trả hàng. Tổng đã thanh toán cộng `final_amount` một lần mỗi đơn PAID, loại CANCELLED và RETURNED. Số tiền gồm phí vận chuyển, đã trừ ưu đãi và chưa trừ phí sàn. Chi trả cho seller và báo cáo theo ngày nhận tiền nằm ngoài phạm vi sprint.
- Top 5 sản phẩm tính theo tổng số lượng trên các đơn đủ điều kiện tính tiền. Ngày trống được hiển thị với giá trị 0.
- Cảnh báo phản ánh hiện trạng trên mọi kỳ, gồm đơn chờ xác nhận, SKU chưa tạm ngừng còn tối đa 5 đơn vị, COD đã giao chưa thu và đơn hủy hoặc trả còn ghi nhận đã thanh toán. Đối soát COD hiện làm thủ công. Dashboard không thực hiện hoàn tiền.

## Kiểm thử

Đã qua 234 bài Maven, 57 bài frontend, TypeScript và Vite build. Bỏ riêng `MySqlSchemaIntegrationTest` vì bài đó tự cập nhật schema MySQL chính ở cổng 3307. Kiểm thử trình duyệt chạy trên cụm Docker riêng với MySQL, Redis, RabbitMQ và Mailpit. Đã qua 32/32 ca Chrome, gồm phân quyền, ghi nhận thanh toán bằng IPN kiểm thử, thay đổi kỳ báo cáo và bố cục 390 px.
