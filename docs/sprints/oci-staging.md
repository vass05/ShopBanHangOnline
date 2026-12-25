# Sprint 3.5 · Triển khai HeliShop thử nghiệm trên Oracle Cloud

## Trạng thái ngày 25/12/2026

Đã kiểm tra mẫu Terraform và bản chạy cục bộ trên Docker. Chưa có tài khoản Oracle, máy chủ hoặc chứng chỉ công khai. Chưa đưa thông tin Gmail hoặc dữ liệu từ máy cá nhân lên mạng. Các lệnh dưới đây dành cho máy chủ staging mới.

## 1. Tạo máy chủ

1. Chủ tài khoản [đăng ký Oracle](https://www.oracle.com/cloud/free/) và tự xác minh. Chọn vùng chính có hỗ trợ Ampere A1. Kiểm tra tài nguyên đang dùng trong tài khoản và [hạn mức Always Free](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm) trước khi triển khai. Mẫu dùng một VM `VM.Standard.A1.Flex` với 2 OCPU, RAM 12 GB, ổ khởi động 50 GB. Hạn mức tính chung cả tài khoản. Vùng có thể hết máy hoặc Oracle có thể thu hồi VM ít hoạt động.
2. Gói `.integration/oci/helishop-oci.zip` trên máy phát triển gồm `main.tf`, `cloud-init.yaml` và `helishop_oci.pub`. Khóa riêng nằm tại `$HOME\.ssh\helishop_oci`. Không chia sẻ khóa riêng hoặc đưa nó vào Git. Muốn tạo lại ZIP trên máy đã có khóa, chạy `.\scripts\New-OracleStack.ps1`. Trên máy mới, tạo cặp khóa Ed25519 ở đường dẫn trên trước.
3. Trong vùng chính, mở **Resource Manager → Stacks → Create stack → My configuration** và [tải ZIP lên](https://docs.oracle.com/en-us/iaas/Content/ResourceManager/Tasks/create-stack-local.htm). Chọn Terraform 1.9 nếu có hoặc bản tương thích từ 1.3 trở lên. Kiểm tra đúng tenancy, compartment và region. Biến `admin_ipv4` là IPv4 Internet của máy quản trị, nhập một địa chỉ, không thêm /32. Đặt `ad_number=1` ở lần đầu.
4. Bỏ chọn **Run apply**. Tạo stack, chạy **Plan**. Mẫu tạo VCN, internet gateway, route table, security list, subnet và một VM Ubuntu 24.04 ARM64. Kiểm tra hạn mức và chi phí ước tính trên Console. Chỉ chạy **Apply** khi các tài nguyên đủ điều kiện miễn phí. Không chọn máy trả phí khi hết dung lượng. Nếu lỗi thiếu máy, thử một availability domain khác có trong vùng trước khi VM được tạo.
5. Lấy `public_ip` trong Output. Chỉ SSH từ IP quản trị, cổng web 80/443 mở công khai. Khi IP mạng nhà thay đổi, sửa `admin_ipv4` rồi kiểm tra lại Plan. Không xóa stack hoặc thay VM để cập nhật ứng dụng.
6. Đăng ký tên miền con [DuckDNS](https://www.duckdns.org/about.jsp) và trỏ bản ghi A tới IPv4 trên. Cấu hình hiện dùng đúng một IPv4 và kết nối trực tiếp đến Caddy. Đợi cloud-init cài Docker, Compose v2 và cron. Kết nối lần đầu bằng lệnh dưới đây. Đối chiếu fingerprint khóa máy chủ với thông tin SSH host key trong log cloud-init qua Console trước khi chấp nhận.

```powershell
ssh.exe -i "$HOME\.ssh\helishop_oci" ubuntu@IP_MAY_CHU
```

## 2. Đưa bản đã kiểm thử lên VM

Từ thư mục gốc trên Windows, thay địa chỉ ví dụ và tên miền. Chọn commit main đã qua CI. Lần đầu, cờ `-Initialize` gửi Gmail và mật khẩu ứng dụng từ `.env.gmail.local` qua SSH đã xác minh. Chỉ dùng nếu đồng ý dùng hộp thư này cho bản demo công khai. Không có mật khẩu trong ZIP hoặc tham số dòng lệnh. Máy chủ tự tạo khóa JWT và mật khẩu dịch vụ trong `~/helishop-staging/.env.staging`. Giữ một bản sao riêng có bảo vệ. Lần cập nhật sau bỏ cờ này.

```powershell
.\scripts\Publish-Oracle.ps1 -Server 203.0.113.10 -Domain ten-shop.duckdns.org -Initialize -EnableAutoUpdate
```

Script chỉ đóng gói file đã commit tại HEAD, giữ riêng volume staging. [Caddy](https://caddyserver.com/docs/automatic-https) cấp chứng chỉ qua DNS và cổng 80/443. API, MySQL, Redis, RabbitMQ và Nginx không publish cổng riêng. Swagger và IPN thử nghiệm bị chặn. VNPAY bị tắt, sử dụng COD. Không nạp dữ liệu local hoặc tài khoản mẫu. Database trống cần được bổ sung danh mục trước khi bán hàng. Kiểm tra Gmail OTP với địa chỉ thử được phép, kiểm tra trang đăng ký và API từ mạng ngoài trước khi chia sẻ.

## 3. Cập nhật và quản lý dữ liệu

- Khi dùng `-EnableAutoUpdate`, cron của ubuntu sao lưu lúc 03:17 theo giờ máy chủ và kiểm tra GitHub mỗi 15 phút. Chỉ dùng với repo công khai đã cấu hình. Chương trình kiểm tra kết quả workflow integration của lần push main gần nhất, sau đó so khớp SHA với main trước khi build. Bảo vệ quyền ghi main. Không cần đặt SSH key lên GitHub.
- Mỗi lần đổi commit, script sao lưu MySQL và ảnh trong `backups`, không sao lưu phiên Redis hoặc tin nhắn đang xử lý. Chỉ thư mục có tệp `complete` mới dùng để khôi phục. Sao chép định kỳ bản đã hoàn tất ra nơi lưu trữ an toàn ngoài VM. Giám sát dung lượng của backup, images, thư mục releases và cache build bằng `df -h` và `docker system df`. Chưa tự xóa các bản cũ.
- Khi đổi bản bị lỗi health check, script thử khởi động lại image trước và tạm ngừng tự cập nhật. Quay lại image không đảo ngược thay đổi schema. Hibernate hiện chạy update, cần kiểm tra tương thích khi thay schema. Phục hồi dữ liệu vào môi trường riêng trước khi quyết định thay dữ liệu hiện tại.
- Các lệnh vận hành trên VM từ tài khoản ubuntu nằm dưới đây. Dùng từng lệnh theo nhu cầu. Sau rollback hoặc lỗi, chỉ bỏ tệp `paused` khi đã kiểm tra lại bản main.

```bash
cd ~/helishop-staging
cat current
bash "releases/$(cat current)/deploy/oci/release.sh" backup
bash "releases/$(cat current)/deploy/oci/release.sh" rollback
```

## Xác minh đã thực hiện

Terraform 1.9.8 với provider oracle/oci 8.29.0 đã qua validate. Cụm độc lập gồm 6 dịch vụ đã trả 200 qua HTTPS cục bộ cho trang đăng ký và API danh mục, 404 cho Swagger và IPN. Kiểm tra đã đọc được dump MySQL và danh sách tệp trong gói ảnh. Script `scripts/test-oci.sh` kiểm tra cổng và mô phỏng phục hồi sau một lần cập nhật lỗi. Chưa thử chuyển đổi hai phiên bản trên máy Oracle. Qua 236 bài backend, 57 bài frontend và build. Loại riêng MySqlSchemaIntegrationTest vì bài này có thể sửa schema của MySQL chính.
