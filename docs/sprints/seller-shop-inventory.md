# Sprint 2 · Gian hàng, ảnh và tồn kho

- `/seller/shop` sửa tên, mô tả, ảnh bìa, logo, địa chỉ lấy và trả hàng. PUT `/api/v1/shops/me` đối chiếu revision để tránh ghi đè khi mở nhiều tab. Chế độ tạm nghỉ dừng nhận đơn mới, giữ quyền quản lý hàng và xử lý đơn đã có. Seller không tự gỡ khóa quản trị.
- `/?shop={id}` hiển thị ảnh, mô tả và sản phẩm theo shop. GET `/api/v1/storefronts/{id}` không trả địa chỉ nội bộ hoặc mã chủ shop.
- POST `/api/v1/shops/me/images` nhận từng ảnh JPEG, PNG tối đa 5 MB và 16 megapixel. Giải mã và ghi lại vào `uploads/shops` với tên ngẫu nhiên. Dùng cùng volume uploads với avatar. Ảnh công khai sau khi tải, kể cả khi chưa lưu biểu mẫu. Chưa có tác vụ dọn ảnh không còn tham chiếu.
- `/seller/products` hỗ trợ ảnh chính, album tối đa 8 ảnh, ảnh SKU và ngừng bán từng SKU. Ngừng SKU cuối làm sản phẩm tự ẩn. Khi mở lại SKU, chọn trạng thái Đang bán cho sản phẩm để hiện trên sàn. Hàng hoàn trả về SKU đang nghỉ vẫn tăng kho thực, không tăng tổng có thể bán.
- Mục Cảnh báo kho liệt kê SKU chưa tạm ngừng còn tối đa 5 đơn vị. Lịch sử lưu trong `stock_movements` theo giao dịch tạo SKU, chỉnh kho, đặt hàng, hủy và trả hàng kể từ khi triển khai. Không tạo dữ liệu giả cho giao dịch cũ.
- Hibernate update bổ sung các cột của shops, product_skus và bảng stock_movements. Sao lưu cả dữ liệu và volume ảnh khi triển khai.

## Kiểm thử

232 bài Maven trên H2 và Redis, 55 bài frontend, TypeScript và Vite build đã qua. Loại bài MySqlSchemaIntegrationTest vì ghi trực tiếp vào MySQL chính.
Đã qua 9/9 ca Chrome trên cụm tích hợp riêng với MySQL, gồm tạm nghỉ, tải ảnh, kiểm tra lịch sử và hoàn kho SKU ngừng bán.
