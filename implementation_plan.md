## Sprint 3.5 · Oracle Cloud staging — 25/12/2026

### Mục tiêu
Đưa bản demo HeliShop lên một VM Ampere A1 trong vùng chính. Giữ dữ liệu local, khóa SSH và cấu hình thư tách khỏi mã nguồn.

### Triển khai
1. Đóng gói mẫu Resource Manager cùng khóa công khai. Kiểm tra đúng vùng, hạn mức miễn phí, IP quản trị và kế hoạch tài nguyên trước khi áp dụng.
2. Dùng Docker Compose với Caddy, volume riêng, cấu hình SMTP ngoài Git và thanh toán COD.
3. Cập nhật theo commit đã kiểm thử, sao lưu MySQL và ảnh, giữ bản chạy trước để quay lại.

### Xác minh
Kiểm tra gói hạ tầng, Docker Compose, trang đăng ký và API trên cụm độc lập. Khi có tài khoản, nghiệm thu trên Oracle bằng HTTPS, OTP và kiểm tra dữ liệu qua lần cập nhật.

## Giao diện đăng nhập và đăng ký — 19/11/2026

Nhánh `feat/streamlined-auth-layout` dùng khung HeliShop gọn cho login/register, tách đăng ký Gmail thành bước gửi mã và bước xác nhận. Giữ Google, duy trì đăng nhập, tài khoản cũ và lựa chọn buyer/seller. Dọn tệp Vite trùng mặc định và gỡ container integration local, giữ volume. Kiểm tra TypeScript, backend/frontend, browser và CI trước khi merge. [Bàn giao](docs/sprints/streamlined-auth-layout.md).

## Google Sign-In — 19/11/2026

Triển khai `feat/google-sign-in`: Google là cách chính, xác minh Gmail qua token Google, bỏ OTP riêng cho luồng Google. Người mới xác minh xong chọn buyer/seller; người cũ xác nhận mật khẩu một lần để liên kết và giữ dữ liệu/quyền. Không tạo hoặc tự nâng admin. Giữ một cụm Docker và form mật khẩu dự phòng. Client ID chính chủ đang chờ người dùng tạo, đã có `.env.google.local` và hướng dẫn. Local đã qua 224 backend tests, 55 frontend tests/build và 11 Chrome cases Google/seller/admin; PR sẽ chạy đầy đủ CI trước merge. Google thật vẫn chờ Client ID chính chủ. [Bàn giao](docs/sprints/google-sign-in.md).

## Một cụm Docker chính — 19/11/2026

Thống nhất `docker-compose.yml` project `webbnhngonline`: frontend localhost, API 8080, npm dev 5173 cùng backend. Start-Local giữ volume/dữ liệu cũ, hostname RabbitMQ và uploads, dừng integration nhưng không xóa volume/seed. SMTP thật từ `.env.gmail.local` do người dùng điền. Đã sao lưu hai database; 5 service healthy, dữ liệu cũ nguyên vẹn, API 200 qua Docker/Vite, admin đọc 7 tài khoản thật. Backend 202 tests, frontend 50 tests/build và các kiểm tra trình duyệt đã pass. PR #18 admin đã merge với 22 browser E2E pass CI. SMTP thật chờ chủ dự án điền cấu hình. [Bàn giao](docs/sprints/single-docker-runtime.md).

## Admin quản lý tài khoản — 19/11/2026

PR #17 Gmail OTP đã merge, CI 3/3 gồm 20 browser tests. Tiếp tục `feat/admin-account-management`: màn `/admin/users`, tìm/lọc/phân trang, khóa/mở khóa buyer/seller; API kiểm tra admin thực trong DB, giữ nguyên shop/đơn. Thêm auth_version/JWT để vô hiệu phiên cũ ngay khi khóa và không hồi sinh sau mở khóa. Không tạo/xóa admin hay đổi role qua API công khai. [Bàn giao](docs/sprints/admin-account-management.md).

## Gmail OTP, admin và một môi trường Docker — 19/11/2026

Theo yêu cầu: Gmail + mật khẩu; đăng ký bắt buộc OTP gửi Gmail; số điện thoại chỉ dùng trong địa chỉ nhận hàng. Triển khai lần lượt theo nhánh/PR: (1) `feat/gmail-registration-otp`, (2) quản lý tài khoản buyer/seller cho admin, (3) thống nhất một cụm Docker chính dùng volume dữ liệu cũ. Giữ dữ liệu integration, chỉ dùng khi kiểm thử. Chạy kiểm thử, cập nhật tài liệu, push và merge từng phần vào main.

Phần 1: đã thêm API/form OTP, giới hạn gửi/nhập sai, tiêu thụ nguyên tử; bỏ đăng nhập và cập nhật phone ở hồ sơ. Cấu hình gửi Gmail riêng trong `.env.gmail.local`, người dùng sẽ điền; không khẳng định gửi Gmail thật khi chưa có cấu hình. [Chi tiết](docs/sprints/gmail-registration-otp.md).

# Kế hoạch đồng bộ frontend và backend HeliShop

## Sửa kết nối Vite/frontend dev — 19/11/2026

Nhánh `fix/frontend-dev-backend-proxy`, baseline `3860291` (PR #15). Frontend 5173 trả 500 do proxy hardcode 8080 trong khi backend hoạt động tại 18080; bản Docker 18000 vẫn gọi API 200. Vite nay đọc server-only `DEV_API_PROXY_TARGET`, mặc định 127.0.0.1:8080, cấu hình local của máy hiện tại trỏ 18080. `/api` và `/uploads` giữ Host frontend, tránh POST bị Spring coi là cross-origin; không nới CORS. Giữ cổng 5173 cố định và API browser `/api/v1`.

Kiểm chứng: **46 frontend tests/build pass**, kiểm thử Vite proxy thật trên cổng ngẫu nhiên cho API/POST Origin/upload; Chrome thật tại 5173 đăng ký 201, đăng nhập/catalog/profile 200, không failed API. Backend 183 pass + 1 schema dev skip. Env local không commit, có template và hướng dẫn đổi giữa 8080/18080. Bàn giao PR → main. [Chi tiết](docs/sprints/frontend-dev-backend-proxy.md).

## Seller xử lý đơn — 19/11/2026

Nhánh `feat/seller-order-fulfillment`, baseline `3cc17cc` (PR #14). Chỉ xử lý đơn bán của shop hiện tại; chưa tích hợp hãng vận chuyển, thu hộ/đối soát COD, hoàn tiền hay dashboard admin.

- API seller danh sách phân trang/tìm mã/lọc trạng thái và thanh toán, chi tiết đơn và các thao tác được phép do server tính. Shop lấy từ JWT + user/shop ACTIVE trong database; chặn đọc/ghi chéo shop và token role cũ.
- PENDING → CONFIRMED → PROCESSING (đóng gói) → SHIPPING (bàn giao) → DELIVERED (ghi nhận thủ công). VNPAY chỉ đóng gói/giao sau PAID. Hủy trước SHIPPING chỉ khi chưa thanh toán/phiên thanh toán đã hết hạn; không hủy đơn PAID hay RETURNED để tránh giả hoàn tiền. Ghi trạng thái không tự đổi paymentStatus.
- Khóa order và kiểm tra expectedStatus khi ghi; request trùng bước hiện tại idempotent, request cũ sau bước khác trả 409. Dùng lifecycle/hoàn kho/cache sẵn có, áp dụng cùng policy cho route status cũ để không bypass.
- Frontend `/seller/orders`: danh sách, bộ lọc/phân trang, chi tiết snapshot hàng/giá/địa chỉ/ghi chú/thanh toán, nút thao tác theo server, lỗi/tải lại/xác nhận thao tác và chống response cũ khi đổi tài khoản. Nối menu shop/header/sản phẩm, giữ theme hiện có.
- Kiểm chứng API/DB/quyền/validation/thanh toán/concurrency/idempotency/cache, frontend tests/build, E2E seller và customer trên Docker thật; kiểm tra Problems sau clean. Cập nhật docs, commit/push, PR và merge main trước bàn giao.

Đã triển khai luồng trên; IPN nay cập nhật tiền mà không tự đóng gói, callback muộn sau hủy vẫn ghi nhận PAID để đối soát và không mở lại đơn. Kiểm chứng: **183 backend tests pass + 1 schema MySQL dev skip; 45 frontend tests/build pass; 18 browser E2E pass**, gồm bốn ca mới. IDE No Problems/Ready sau clean, không cần nạp lại cache. [Bàn giao](docs/sprints/seller-order-fulfillment.md).

## Ổn định Java IDE — 16/11/2026

Nhánh `fix/java-build-output-isolation`: profile m2e tự động đưa class/generated sources của IDE sang `.ide-build`, CLI/CI/Docker giữ `target`. Bỏ ignore incomplete classpath/autoUpdate sai scope; dùng Release mới nhất với auto update, không pin. Kiểm chứng `clean test` 168 pass + 1 skip khi IDE mở; hash class/mapper IDE giữ nguyên, Problems 0. Thêm file/package tạm: 1 lỗi cố ý → sửa tự hết → clean test-compile vẫn 0 → xóa probe. Bàn giao PR vào main. [Chi tiết](docs/sprints/java-build-output-isolation.md).

## Sản phẩm/SKU seller — 16/11/2026

Nhánh `feat/seller-product-sku-management`, tiếp sau mở gian hàng. Dùng project-roadmap-manager và git-push-enforcer, bàn giao nhánh → kiểm thử → PR → main.

- API seller riêng để đọc danh sách phân trang/tìm theo tên/trạng thái, xem chi tiết, tạo sản phẩm kèm SKU đầu tiên, sửa thông tin/ẩn-hiện, thêm và sửa SKU. Server xác định shop từ tài khoản SELLER ACTIVE và shop ACTIVE; chặn truy cập chéo shop, không nhận owner/shop từ form.
- Giá/tổng kho sản phẩm tính từ SKU. Giá dương, kho không âm, mã SKU duy nhất, thuộc tính biến thể nhất quán; sửa SKU bắt buộc version hiện tại để chặn ghi đè tồn kho sau checkout. Khóa SKU theo ID trước product, cùng thứ tự checkout; xóa cache sau commit. API cũ không được ghi đè aggregate của sản phẩm đã có SKU.
- Frontend `/seller/products`: tạo/sửa sản phẩm, danh mục, URL ảnh, trạng thái; quản lý biến thể/giá/giá gốc/kho; phân trang và trạng thái lỗi, tải lại khi xung đột. Giữ theme hiện tại, không mở rộng sang đơn bán/admin hoặc xóa cứng SKU đang được đơn/giỏ tham chiếu.
- Kiểm chứng API/DB/phiên/quyền/validation/concurrency/cache, frontend service/build và E2E seller → catalog → giỏ/checkout. Kiểm tra Problems trong IDE sau build trước khi báo hoàn thành; không để Maven clean giữ chẩn đoán MapStruct cũ.

Kết quả: backend clean test **168 pass, 1 schema MySQL dev skip, 0 failure/error**; frontend **40/40 tests và production build pass**; **14/14 browser E2E pass**, gồm ba ca mới trên MySQL thật. Java Ready, Problems 0; đã thử thêm package/file tạm, tạo một lỗi có chủ đích và sửa về 0 tự động rồi xóa file thử. Chi tiết: [bàn giao sản phẩm/SKU](docs/sprints/seller-product-sku-management.md).

## Mở gian hàng — 14/11/2026

Nhánh `feat/seller-shop-onboarding`. Theo yêu cầu mới, chỉ triển khai mở gian hàng; các chức năng seller tiếp theo và thay đổi theme chờ người dùng yêu cầu.

- Backend: GET/POST `/api/v1/shops/me`, DTO chuẩn ApiResponse/OpenAPI; chỉ SELLER đang hoạt động, chủ shop lấy từ danh tính đã xác minh; một tài khoản một shop, tên shop duy nhất, khóa tài khoản và ràng buộc database chống tạo trùng đồng thời.
- Frontend: trang `/seller/shop` có form tên/mô tả, trạng thái loading/error/success và xem shop đã lưu; đăng ký/đăng nhập seller cùng liên kết Kênh người bán trỏ vào đúng luồng. Giữ giao diện hiện có.
- Kiểm chứng: API validation/phân quyền, persistence/concurrency/duplicate, frontend service và browser đăng ký seller → mở shop → tải lại/đăng nhập lại. Chạy backend tests, frontend tests/TypeScript/build, PR riêng và merge main trước khi bàn giao.
- Chính sách đợt này: một SELLER một shop; shop mới ACTIVE ngay, chưa thêm luồng admin duyệt. Không nâng vai trò CUSTOMER tự động, không nhận ownerId/status từ form.

Ngày rà soát: **13/11/2026 (Asia/Saigon)**. Baseline mã nguồn: `acdd254`.

## Tiến độ triển khai theo chức năng

Theo yêu cầu ngày 13/11/2026: mỗi chức năng có nhánh riêng, kiểm thử, PR vào main và merge trước khi bắt đầu chức năng tiếp theo. Quy trình PR này thay cho push trực tiếp main.

| Chức năng | Nhánh | Trạng thái kiểm chứng |
| --- | --- | --- |
| Định danh và quyền sở hữu tài nguyên | `fix/identity-and-resource-ownership` | PR #1 đã merge; backend 109/109 tests pass |
| Phiên đăng nhập và refresh token | `fix/auth-session-persistence` | PR #2 đã merge; frontend 10/10 tests và production build pass |
| OTP khôi phục mật khẩu | `fix/password-reset-otp` | PR #3 đã merge; backend 116/116 tests pass |
| Giỏ hàng Redis | `feat/redis-cart-integration` | PR #4 đã merge; frontend 15/15 tests và production build pass |
| Checkout, voucher/phí và nhiều shop | `feat/server-checkout-and-pricing` | PR #5 đã merge; backend 130/130 tests pass; frontend 18/18 tests và build pass |
| Lịch sử đơn và hủy đơn | `feat/order-history-and-cancellation` | PR #6 đã merge; backend 132/132 tests; frontend 22/22 tests/build pass |
| VNPAY và kết quả thanh toán | `fix/vnpay-return-and-ipn` | PR #7 đã merge; backend 144/144 tests; frontend 26/26 tests/build pass |
| Catalog và phân trang | `feat/server-catalog-pagination` | PR #8 đã merge; backend 149/149 tests; frontend 30/30 tests/build pass |
| Docker và uploads | `fix/docker-runtime-and-uploads` | PR #9 đã merge; backend 152/152 tests; frontend 31/31 tests/build pass; 5/5 Docker healthy, upload giữ nguyên sau tạo lại backend |
| E2E và CI | `test/browser-checkout-and-ci` | [PR #10](https://github.com/vass05/ShopBanHangOnline/pull/10); 7/7 browser E2E pass trên cụm thật; 152 backend tests, 31 frontend tests/build pass; workflow 3 jobs |
| Mở gian hàng | `feat/seller-shop-onboarding` | GET/POST shop của mình, đăng ký/đăng nhập seller → `/seller/shop`; 157 backend tests pass, 1 test MySQL dev skip; 35 frontend tests/TypeScript/build pass; 11/11 browser E2E pass (4 ca mới trên MySQL thật). Bàn giao qua PR riêng; phần seller tiếp theo chờ yêu cầu. |
| Sản phẩm/SKU seller | `feat/seller-product-sku-management` | Tạo nguyên tử sản phẩm/SKU, sửa giá/kho theo version, ẩn bán; 168 backend tests pass + 1 skip, frontend 40 tests/build và 14 browser E2E pass; bàn giao PR riêng vào main. |
| Seller xử lý đơn | `feat/seller-order-fulfillment` | Danh sách/chi tiết riêng shop, xác nhận/đóng gói/bàn giao/đã giao, payment gate và expectedStatus; 183 backend pass + 1 skip, frontend 45 tests/build và 18 browser E2E pass; PR riêng vào main. |

## 1. Kết luận và phạm vi kiểm chứng

**Luồng mua hàng khách hàng đã được đồng bộ và kiểm chứng trên Docker cục bộ:** catalog, phiên/OTP, giỏ Redis, địa chỉ/checkout, đơn mua/hủy, thanh toán chờ IPN và ảnh đại diện. Bộ browser E2E dùng MySQL, Redis, RabbitMQ, Nginx và SMTP Mailpit thật; không gọi ngân hàng hoặc gửi email ra ngoài. Chi tiết: [bàn giao E2E/CI](docs/sprints/integration-10-browser-ci.md).

Điều kiện phát hành Internet còn cần merchant VNPAY/callback công khai, SMTP/Cloudinary của đơn vị vận hành, HTTPS, backup và migration có kiểm soát. Dashboard admin/seller, đánh giá, chat, vận chuyển ngoài và payment-group nhiều shop vẫn là phần mở rộng đã loại khỏi đợt này.

Các ma trận và bằng chứng rà soát bên dưới ghi nhận baseline `acdd254`. Tiến độ sửa hiện tại nằm ở bảng theo chức năng phía trên; chỉ đánh dấu hoàn thành phần đã kiểm chứng và bàn giao qua PR.

Bằng chứng baseline trước khi triển khai:

- Backend: `cd backend; .\mvnw.cmd test` — **103 tests, 0 failures, 0 errors, 0 skipped**.
- Frontend: `tsc --noEmit` ở thư mục frontend — exit 0; kiểm tra chính bằng `npm run build` (`tsc -b && vite build`) — **thành công, 1707 modules**. `tsconfig.json` gốc dùng project references nên không dùng riêng `--noEmit` để kết luận đã kiểm tra toàn bộ ứng dụng.
- Build frontend lần đầu bị sandbox chặn tiến trình esbuild (`spawn EPERM`); chạy lại ngoài sandbox thành công, không sửa mã nguồn.
- Các test backend dùng cấu hình H2; bài test tên E2E payment/email có mock RabbitTemplate, EmailService và Redis. Kết quả này chưa chứng minh trình duyệt, MySQL, Redis, RabbitMQ, SMTP và cổng VNPAY thật hoạt động cùng nhau.
- Chưa chạy browser E2E, chưa khởi động hoặc kiểm chứng toàn bộ cụm production Docker trong lần rà soát này.

## 2. Ma trận baseline trước khi triển khai

| Luồng | Frontend hiện tại | Backend hiện tại | Kết luận / việc cần làm |
| --- | --- | --- | --- |
| Đăng ký / đăng nhập | POST `/auth/register`, `/auth/login`; chuyển `userId` thành `user.id` | Cùng route và trường dữ liệu chính trong AuthResponse | Khớp ở mức hợp đồng; bổ sung kiểm chứng trình duyệt và chặn tự cấp vai trò ADMIN |
| Refresh / logout | Đọc `data.data.accessToken`, hàng đợi request, POST logout | Có refresh-token và logout | Khớp route/payload; interceptor chưa đồng bộ access token mới vào Zustand; persist vẫn ghi token vào localStorage khi bỏ ghi nhớ; cần kiểm thử hết phiên và đăng nhập sai |
| Hồ sơ / mật khẩu | profileService GET/PUT `/users/me`, PUT password | Cùng route và DTO | Khớp ở mức hợp đồng; kiểm chứng lỗi validation và trạng thái phiên |
| Sổ địa chỉ trong hồ sơ | CRUD `/users/me/addresses`, chọn mặc định | Cùng route và tên trường | Khớp ở mức hợp đồng; checkout chưa sử dụng dữ liệu này |
| Avatar | Multipart `file`, URL `/uploads/...` bị nối cố định localhost | Lưu file vào `uploads/avatars`, trả URL tương đối | Local có cấu trúc tương thích; Docker còn thiếu proxy uploads, volume và thư mục ghi được cho appuser; thống nhất giới hạn multipart |
| Danh mục | GET `/categories/tree` | Trả cây danh mục trong ApiResponse | Khớp cơ bản; mapper trang chủ chỉ giữ thêm một cấp children |
| Catalog / chi tiết SKU | GET `/products?size=50`, `/products/{id}`; có mapper `skus → productSkus` và JSON thuộc tính | Trả PageResponse.items, ProductResponse.skus | Khớp phần chính nhờ mapper; vẫn tự tạo lượt bán, lượt đánh giá, giá gốc và thông tin shop; PDP tự tạo SKU khi thiếu dữ liệu |
| Tìm kiếm / lọc / sắp xếp | Xử lý trên tối đa 50 sản phẩm đã tải | Có keyword, categoryId, khoảng giá, minRating, sortBy, page bắt đầu từ 1 | Chưa khai thác đúng API; tìm kiếm không bao phủ toàn catalog |
| Giỏ hàng | Zustand persist `helishop-cart-storage-v2`; thêm/sửa/xóa cục bộ | Redis HASH và API GET/POST/PUT/DELETE `/cart` | Chưa nối API nghiệp vụ. Dashboard chỉ có request thử GET cart |
| Checkout COD | Tạo ID ngẫu nhiên, mã đơn và lưu local | POST `/orders/checkout?customerId=...`, kiểm giá SKU và khóa trừ kho | Chưa nối: không tạo đơn MySQL, không trừ kho backend |
| Đơn mua / hủy / mua lại | Đọc local store, hủy bằng updateOrderStatus cục bộ; mua lại dùng productId=1, stock=50 | GET đơn theo ID/mã/customer; PATCH status | Chưa nối; cần gọi API và xác thực SKU/tồn kho khi mua lại |
| VNPAY | Gửi `{orderId, bankCode}`; lỗi API vẫn chuyển trang success; tự gán PAID | DTO yêu cầu `{orderCode, bankCode?, language?}`; chỉ IPN cập nhật DB | Lệch payload và nguồn trạng thái; phải sửa trước nghiệm thu thanh toán |
| Trang kết quả thanh toán | Tin query `status=success` / response code; không kiểm chứng server; đọc trực tiếp vnp_Amount | Return endpoint trả ApiResponse JSON đã kiểm chữ ký; amount backend đã chia 100 | Chưa có cầu nối return → UI; nếu đọc vnp_Amount thô UI hiển thị gấp 100 lần |
| Địa chỉ checkout | Dùng DEFAULT_ADDRESS, tự chỉnh trên trang | Sổ địa chỉ người dùng đã có API | Chưa nối; chuyển sang chọn địa chỉ của tài khoản hiện hành |
| Voucher / phí vận chuyển | Danh sách mã và phí cố định; tự tính và áp dụng giảm giá | Có entity Voucher nhưng chưa có API áp dụng; checkout đang đặt shippingFee/discountAmount bằng 0 | Chưa khớp tiền thanh toán; cần backend báo giá và kiểm lại khi đặt |
| Nhiều shop | UI nhóm giỏ theo shop, đơn local gán shop đầu tiên | Checkout trả một đơn, chưa gán shop từ request/SKU | Chưa có cơ chế tách đơn thật; cần hợp đồng checkout theo từng shop |
| Seller / Admin | Dashboard chủ yếu hiển thị phiên và thử interceptor | Có tạo/sửa sản phẩm, chưa có API tổng hợp dashboard vận hành | Chưa có màn quản trị bán hàng hoàn chỉnh; làm sau luồng khách hàng |
| Docker frontend → backend | `.env`, `.env.development` và fallback Axios dùng localhost:8080 | Nginx đã proxy `/api/` | Chạy từ máy khác sẽ gọi backend trên máy người xem; dùng `/api/v1` cùng origin và cấu hình ở thời điểm build |

## 3. Bằng chứng trọng yếu

- [Giỏ hàng cục bộ](frontend/src/store/useCartStore.ts), [đơn hàng cục bộ](frontend/src/store/useOrderStore.ts).
- [Checkout](frontend/src/pages/CheckoutPage.tsx): DEFAULT_ADDRESS, AVAILABLE_VOUCHERS, tạo ID ngẫu nhiên, addOrder/removeSelected trước khi gọi thanh toán, gửi orderId và fallback success.
- [OrdersPage](frontend/src/pages/OrdersPage.tsx): đọc store và hủy cục bộ. [PaymentResultPage](frontend/src/pages/PaymentResultPage.tsx): tin query và không chuẩn hóa vnp_Amount.
- [DTO thanh toán](backend/src/main/java/com/helishop/core/modules/payment/dto/CreatePaymentUrlRequest.java), [return controller](backend/src/main/java/com/helishop/core/modules/payment/controller/PaymentController.java), [payment service](backend/src/main/java/com/helishop/core/modules/payment/service/PaymentService.java).
- [CheckoutRequest](backend/src/main/java/com/helishop/core/modules/order/dto/CheckoutRequest.java), [OrderResponse](backend/src/main/java/com/helishop/core/modules/order/dto/OrderResponse.java), [OrderService](backend/src/main/java/com/helishop/core/modules/order/service/OrderService.java).
- [API client](frontend/src/lib/api.ts), [auth store](frontend/src/store/useAuthStore.ts), [Nginx](frontend/nginx.conf), [Docker backend](backend/Dockerfile), [Compose production](docker-compose.production.yml).

## 4. Lỗi cần xử lý trước khi nối luồng mua hàng

1. **Định danh và quyền sở hữu:** SecurityUtils ưu tiên customerId do client cung cấp; OrderController nhận customerId trực tiếp; API đọc/cập nhật đơn chỉ yêu cầu đăng nhập và service chưa kiểm tra chủ sở hữu. Chuyển sang danh tính trong SecurityContext, kiểm tra quyền theo đơn/shop và giới hạn chuyển trạng thái theo vai trò.
2. **Vai trò đăng ký:** RegisterRequest nhận enum gồm ROLE_ADMIN và AuthService dùng trực tiếp. Chỉ cho đăng ký vai trò được phép; việc cấp quyền quản trị phải qua luồng quản trị riêng.
3. **OTP:** forgot-password hiện trả OTP trong thông điệp API và ghi OTP vào log, kể cả khi gửi SMTP thất bại. Bỏ nội dung thử nghiệm ở môi trường vận hành, xử lý lỗi gửi thực tế và giới hạn thử/gửi mã.
4. **Số lượng và vòng đời đơn:** CheckoutRequest.ItemRequest chỉ có NotNull, chưa có ràng buộc số lượng dương; service chưa kiểm tra quantity > 0 trước phép trừ kho. Thêm validation và kiểm tra nghiệp vụ; ràng buộc chuyển trạng thái, chống hoàn kho lặp khi gọi đồng thời.
5. **Thanh toán:** Không đánh dấu PAID từ browser. Xóa fallback success, dùng trạng thái xác nhận từ backend và IPN. Bổ sung kiểm chứng IPN trùng/đồng thời, số tiền sai, đơn đã hủy và sự kiện email chỉ phát một lần theo nghiệp vụ.

## 5. Hợp đồng dữ liệu mục tiêu

Giữ `ApiResponse<T>` cho API ứng dụng. IPN giữ nguyên định dạng riêng của VNPAY, không bọc thêm ApiResponse.

| Thành phần | Chênh lệch hiện tại | Quyết định triển khai |
| --- | --- | --- |
| Product | Backend `skus`, `skuAttributes` là chuỗi JSON; UI `productSkus`, `attributes` | Tách DTO API và view model, dùng một mapper chung cho trang chủ/PDP; không tự tạo SKU mua được |
| Cart | Backend `shops`, `productTitle`, `skuVariant`, `stockAvailable`; UI `shopGroups`, `productName`, `attributes`, `stockQuantity` | Dùng DTO backend làm hợp đồng và mapper có kiểu; badge lấy totalQuantity, không nhầm totalItems là số lượng |
| Order | Backend `orderStatus`, `finalAmount`, `productNameSnapshot`, `priceAtPurchase`, `subtotal`; UI `status`, `totalAmount`, `productName`, `unitPrice`, `totalPrice` | Phân biệt tiền hàng và tiền cuối; mapper rõ ràng; bổ sung shopName và thông tin hiển thị còn thiếu nếu cần |
| PaymentStatus | Backend có UNPAID, UI union thiếu UNPAID | Bổ sung đầy đủ trạng thái và nhãn UI; tách trạng thái giao hàng khỏi trạng thái trả tiền |
| Address | Hồ sơ dùng recipientName/provinceCity/streetAddress; checkout dùng receiverName/province/detailAddress | Dùng một DTO API chung và snapshot địa chỉ tại thời điểm đặt |
| Pagination | Backend bắt đầu page=1, Dashboard có request thử page=0 | Thống nhất page=1; tiêu thụ items/totalPages/totalElements và lọc ở server |

Thiết kế **đề xuất**, chưa có trong backend hiện tại:

- Endpoint báo giá checkout nhận SKU/số lượng, địa chỉ, phương thức giao hàng và voucher; server trả tiền theo từng shop và tổng cuối.
- Checkout nhiều shop tạo một nhóm đơn trong một giao dịch DB, mỗi đơn gắn đúng shop; khóa SKU theo thứ tự xác định để giảm deadlock. Chốt response danh sách đơn trước khi sửa frontend.
- Giai đoạn đầu thanh toán VNPAY **từng đơn theo shop** qua orderCode; không gửi tổng tiền nhiều đơn vào endpoint vốn chỉ hỗ trợ một đơn. Thanh toán một lần cho cả nhóm cần payment-group riêng, là phần mở rộng.
- Idempotency key cho checkout; backend tính lại giá, voucher, tồn kho và phí khi ghi đơn, không tin tổng tiền client.
- API đơn của tài khoản hiện hành hoặc endpoint cũ đã kiểm quyền; khách chỉ hủy đơn trong trạng thái cho phép, seller chỉ quản lý đơn thuộc shop.
- Trình duyệt tới `/payment-result` qua redirect của backend hoặc frontend gửi query return về endpoint xác minh; UI đọc đơn từ backend, có trạng thái chờ IPN và thử thanh toán lại.

## 6. Kế hoạch triển khai theo thứ tự phụ thuộc

Ước lượng sơ bộ cho một lập trình viên, chưa gồm thời gian chờ tài khoản nhà cung cấp; điều chỉnh sau giai đoạn 1.

| Giai đoạn | Ưu tiên / ước lượng | Công việc | Tiêu chí nghiệm thu |
| --- | --- | --- | --- |
| 1. Chốt hợp đồng và quyền truy cập | P0 / 2–3 ngày | Tách DTO/view model; chuẩn hóa ApiResponse và enum; sửa định danh, ownership, role đăng ký, OTP, quantity và chuyển trạng thái; sửa phiên/refresh | Tài khoản A không đọc/sửa giỏ, đơn, sản phẩm shop của B; không tự đăng ký ADMIN; quantity <= 0 bị chặn; đăng nhập sai không gây vòng refresh; không ghi nhớ không lưu token bền vững |
| 2. Giỏ hàng Redis | P0 / 1–2 ngày, sau GĐ1 | cartService typed; nối thêm/sửa/xóa/xóa nhiều; tải giỏ theo phiên, xử lý giỏ khách khi đăng nhập; đồng bộ badge và lựa chọn, xóa cache khi đổi tài khoản | Reload hoặc đăng nhập thiết bị khác thấy đúng giỏ server; không lẫn tài khoản; hết hàng báo lỗi; TTL được gia hạn 30 ngày, response nhóm đúng shop |
| 3. Checkout COD và đơn mua | P0 / 3–4 ngày, sau GĐ1–2 | Dùng sổ địa chỉ; báo giá server, voucher/phí thật; checkout nhóm đơn theo shop, idempotency; đọc/hủy đơn qua API; bỏ ID/stock tự tạo | Mua 2 shop sinh đúng đơn và tiền; DB lưu đơn, kho trừ đúng; bấm lặp không tạo trùng; lỗi không báo thành công; hủy hợp lệ hoàn kho một lần; giỏ xóa đúng SKU đã đặt thành công |
| 4. Thanh toán VNPAY | P0 / 2–3 ngày, sau GĐ3 | Gửi orderCode thật; cấu hình credential/return/IPN; điều hướng về UI, xác minh và đọc trạng thái server; retry payment cho đơn chưa trả | Thành công/thất bại/hủy/chữ ký sai/sai tiền/IPN chậm hoặc lặp đều hiển thị đúng; VND đúng đơn vị; PAID chỉ theo xác nhận backend; không có fallback success |
| 5. Catalog và triển khai Docker | P1 / 2–3 ngày, sau hợp đồng GĐ1, nghiệm thu sau GĐ4 | Query/filter/pagination server; bỏ số liệu bán hàng tự dựng; `/api/v1` cùng origin; proxy uploads với ưu tiên location đúng trước regex ảnh; volume/quyền ghi avatar; env ngoài mã nguồn; hướng dẫn seed và giữ volume | Tìm thấy sản phẩm ngoài 50 dòng đầu; zero stock không thành hàng có sẵn; frontend truy cập từ máy khác gọi đúng API; avatar tải lại được sau recreate; cụm production healthy |
| 6. Kiểm chứng tích hợp và bàn giao | P0 cho phát hành / 2–3 ngày, sau GĐ1–5 | Browser E2E cho login → SKU → cart → COD/VNPAY → orders/cancel; dùng MySQL/Redis/RabbitMQ thật trong môi trường kiểm thử; kiểm tra SMTP/DLQ; tạo CI build/test; cập nhật README/ROADMAP/MEMORY | Có bằng chứng chạy luồng xuyên suốt; không mất/nhầm giỏ hoặc đơn giữa tài khoản; xác minh stock/payment trong DB và Redis; toàn bộ build/test pass; commit và push origin/main |

Tổng sơ bộ: **12–18 ngày làm việc**. Seller/Admin CRUD, chat, review, thông báo và dashboard kinh doanh là giai đoạn mở rộng sau khi nghiệm thu luồng mua hàng; không dùng màn debug hiện tại để đánh dấu đã xong các chức năng này.

## 7. Điều kiện hạ tầng trước nghiệm thu production

- Kiểm tra Compose project và container đang có trước khi chạy cụm mới: dev/prod cùng dùng các cổng 8080, 3307, 6379, 5672. Chọn cụm và volume dữ liệu rõ ràng; không chạy cả hai với port mapping trùng, không dùng `down -v` để chuyển môi trường.
- Production Compose dùng bộ volume MySQL riêng; không giả định dữ liệu đã seed ở cụm dev tự xuất hiện trong cụm production. Seed có kiểm soát trên môi trường kiểm thử, không ghi đè dữ liệu đang dùng.
- Cấu hình SMTP, Cloudinary nếu sử dụng, VNPAY sandbox hợp lệ và callback công khai cho IPN. Các giá trị mẫu trong application.yml chưa phải cấu hình nhà cung cấp đã được xác minh.
- Frontend Vite lấy biến môi trường khi build; đặt biến ở container Nginx sau khi build không tự thay URL trong bundle. Ưu tiên URL tương đối để dùng chung origin.
- Chuẩn bị persistent storage cho uploads, backup DB và bước kiểm tra health/log sau khởi động; kiểm chứng build image và quyền ghi trên đúng appuser.

## 8. Definition of Done cho đợt đồng bộ

- Mọi thao tác mua hàng chính dùng dữ liệu backend, UI phản ánh loading/error/empty và không tự báo giao dịch thành công.
- Bảo toàn Redis HASH TTL 30 ngày, phân nhóm shop, khóa PESSIMISTIC_WRITE khi đặt hàng và DLQ cho worker quan trọng.
- Có test quyền sở hữu/role, số lượng, tồn kho đồng thời, hủy/hoàn kho, idempotency checkout/payment và lỗi dịch vụ ngoài.
- Build frontend, test backend và browser E2E trên môi trường tích hợp đạt; Swagger và hợp đồng được cập nhật.
- Mỗi giai đoạn có ghi nhận kết quả thực tế, tổng kết sprint trong docs/sprints khi hoàn thành sprint, commit Conventional Commits và push origin/main; không tuyên bố hoàn thành chỉ dựa trên build.
