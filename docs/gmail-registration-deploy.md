# Đăng ký bằng Gmail và triển khai bản demo HeliShop

## Quy tắc đăng ký

1. Tại `/register`, nhập Gmail và bấm **Gửi OTP về Gmail**. API `POST /api/v1/auth/register/otp` gửi mã 6 số dùng một lần, có hiệu lực 10 phút. Mỗi hộp thư được yêu cầu tối đa 5 lần mỗi giờ, cách nhau ít nhất 60 giây. Nhập sai 5 lần sẽ hủy mã.
2. Nhập OTP, mật khẩu, xác nhận mật khẩu và chọn người mua hoặc người bán. Chỉ `POST /api/v1/auth/register` tạo tài khoản. Gmail đã đăng ký được hướng dẫn đăng nhập hoặc khôi phục mật khẩu.
3. Ví dụ `mai.lan@gmail.com` và `MaiLan+shop@gmail.com` dùng cùng khóa `mailan@gmail.com`. Địa chỉ nhận thư được giữ nguyên sau khi chuyển chữ thường. Cả hai cách viết dùng chung giới hạn OTP. Tài khoản mới đăng nhập và khôi phục bằng các cách viết tương đương.
4. Đăng nhập Google vẫn hoạt động cho tài khoản đã liên kết. Tài khoản có mật khẩu cần xác nhận mật khẩu để liên kết. Google chưa có tài khoản nhận HTTP 404 và hướng dẫn đăng ký OTP. Cả bước cấp và bước dùng ticket đều kiểm tra tài khoản tồn tại.

Khi nâng cấp, sao lưu MySQL trước khi Hibernate cập nhật schema. Cột `users.gmail_key` có chỉ mục duy nhất cho các đăng ký mới. Dữ liệu cũ có khóa trống được kiểm tra theo email khi đăng ký. Giữ nguyên các tài khoản cũ kể cả khi có địa chỉ trùng hộp thư. Người dùng cũ nên dùng địa chỉ từng đăng ký. Không tự gộp đơn hàng hoặc quyền. Dùng câu lệnh sau để rà soát nhóm trùng trong MySQL.

```sql
SELECT REPLACE(SUBSTRING_INDEX(SUBSTRING_INDEX(LOWER(email), '@', 1), '+', 1), '.', '') AS mailbox,
       COUNT(*) AS accounts
FROM users
WHERE LOWER(SUBSTRING_INDEX(email, '@', -1)) IN ('gmail.com', 'googlemail.com')
GROUP BY mailbox HAVING COUNT(*) > 1;
```

## Gửi OTP qua Gmail thật

Dùng một hộp thư gửi riêng, bật xác minh hai bước và tạo [mật khẩu ứng dụng Google](https://support.google.com/mail/answer/185833?hl=vi) nếu tài khoản cho phép. Điền vào `.env.gmail.local` khi chạy trên Windows, hoặc `.env.production` trên máy chủ. Không đưa mật khẩu vào Git, frontend hoặc ảnh chụp màn hình. [Cấu hình SMTP Gmail](https://support.google.com/mail/answer/7104828?hl=en) dùng STARTTLS.

```dotenv
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=
SMTP_PASSWORD=
SMTP_AUTH=true
SMTP_STARTTLS=true
```

Điền email gửi vào `SMTP_USERNAME` và mật khẩu ứng dụng vào `SMTP_PASSWORD`. Từ thư mục gốc dự án trên Windows, chạy `.\scripts\Start-Local.ps1` để build lại và nạp cấu hình. Kiểm tra với Gmail nhận thử tại `http://localhost/register`. Bản kiểm thử tự động dùng Mailpit, không xác nhận thư đến Gmail thật.

## Demo nhanh từ máy cá nhân

Dùng dữ liệu thử. Khi web đã chạy ở cổng 80 và đã cài cloudflared, chạy `cloudflared tunnel --url http://localhost:80`. [Cloudflare Quick Tunnel](https://developers.cloudflare.com/tunnel/get-started/quick-tunnels/) cung cấp địa chỉ HTTPS tạm thời. Ai có liên kết đều có thể truy cập. Dừng tiến trình hoặc tắt máy sẽ ngắt kết nối. Không dùng URL tạm cho callback thanh toán hoặc dịch vụ lâu dài.

## Máy chủ độc lập cho bản demo

**Chi phí và giới hạn.** Tại thời điểm kiểm tra, [Oracle Always Free](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm) cho phép tổng 2 OCPU và 12 GB RAM trên Ampere A1, 200 GB đĩa gồm cả ổ khởi động. Chọn một VM Ubuntu ARM64 trong vùng chính, 2 OCPU, 12 GB RAM và ổ 50 GB nếu còn tài nguyên. Kiểm tra nhãn Always Free và ước tính chi phí trước khi tạo. Oracle có thể hết máy hoặc thu hồi máy nhàn rỗi. [Điều kiện đăng ký](https://www.oracle.com/cloud/free/faq/) có bước xác minh thẻ. Sao lưu MySQL và volume ảnh ra ngoài VM.

**Cấu hình.** Bảy image của dự án đều có bản ARM64 theo thông tin registry đã kiểm tra. Cấu hình cổng dưới đây đã qua Docker Compose config. Chưa chạy ứng dụng trên VM Oracle thực tế.

1. Cài Docker Engine, Compose v2, Git và Caddy trên VM. Trỏ tên miền con [DuckDNS miễn phí](https://www.duckdns.org/about.jsp) tới IP công khai. Mở cổng TCP 80 và 443 tới Caddy, giới hạn SSH cho IP quản trị. Giữ MySQL, Redis, RabbitMQ, API và cổng web nội bộ trên localhost.
2. Lấy mã nhánh `main`. Tạo tệp bí mật một lần trên Windows bằng `.\scripts\Initialize-Environment.ps1` trong bản sao riêng, chuyển `.env.production` tới thư mục gốc dự án trên VM qua SSH và đặt quyền `chmod 600 .env.production`. Giữ nguyên thông tin kết nối nếu đã có volume. Không dùng mật khẩu mẫu `GENERATE`.
3. Điền SMTP theo hướng dẫn trên. Đặt các biến sau, thay tên miền ví dụ bằng tên đã tạo. Có thể để trống `GOOGLE_CLIENT_ID` nếu chỉ cần đăng nhập bằng mật khẩu. Dùng COD đến khi cấu hình xong thông tin và callback VNPAY.

```dotenv
FRONTEND_PORT=127.0.0.1:18000
VITE_API_BASE_URL=/api/v1
CORS_ALLOWED_ORIGINS=https://ten-shop.duckdns.org
VNP_DISABLED=true
```

4. Từ thư mục gốc trên VM, kiểm tra cấu hình và khởi chạy năm dịch vụ.

```sh
docker compose --env-file .env.production -f docker-compose.production.yml config --quiet
docker compose --env-file .env.production -f docker-compose.production.yml up -d --build --wait
docker compose --env-file .env.production -f docker-compose.production.yml ps
```

5. Đặt cấu hình [Caddy reverse proxy](https://caddyserver.com/docs/quick-starts/reverse-proxy) trên máy chủ. Đổi hostname, kiểm tra cấu hình và nạp lại dịch vụ Caddy. Caddy cấp HTTPS khi DNS và cổng công khai đã sẵn sàng. Nginx trong frontend chuyển tiếp API và ảnh.

```caddyfile
ten-shop.duckdns.org {
    @docs path /swagger-ui* /v3/api-docs*
    respond @docs 404
    reverse_proxy 127.0.0.1:18000
}
```

6. Thử mở trang qua HTTPS từ mạng khác, đăng ký bằng OTP, đăng nhập, tải ảnh và tạo đơn COD thử. Kiểm tra tài khoản trùng bị chặn và ảnh vẫn còn sau khi khởi động lại. Kiểm tra hạn mức và khả năng khôi phục bản sao lưu trước khi dùng dữ liệu thật.
