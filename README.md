# Property Manager

Hệ thống quản lý mặt bằng trung tâm thương mại, hợp đồng thuê, hóa đơn, thanh toán, ticket hỗ trợ và thông báo. Repository hiện gồm frontend React, backend Java Spring Boot theo module và dịch vụ chatbot riêng.

## Công nghệ

- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS.
- **Backend:** Java 21, Spring Boot 4, Maven, Spring Data JPA.
- **Dữ liệu:** MariaDB.
- **Tích hợp:** RabbitMQ cho sự kiện ticket/thông báo; Cloudinary để lưu ảnh và video.
- **Chatbot:** dịch vụ Python độc lập trong `chatbot/`.

## Cấu trúc repository

```text
property_manager_java/
├── Frontend/                 # Ứng dụng web React
├── backend/
│   ├── src/                  # BackendApplication: launcher chạy các service
│   ├── shared/               # Thành phần dùng chung, gồm Cloudinary storage
│   ├── gateway/              # Gateway HTTP cho frontend
│   ├── identity/             # Tài khoản, hồ sơ, xác thực và phân quyền
│   ├── premise/              # Mặt bằng, vị trí và thông tin cho thuê
│   ├── contract/             # Hợp đồng, hóa đơn, biên nhận và tài chính
│   ├── payment/              # Tích hợp thanh toán
│   └── ticketandnotification/ # Ticket, thông báo và RabbitMQ
└── chatbot/                  # Dịch vụ chatbot độc lập
```

Các module ứng dụng backend chạy thành các tiến trình riêng. `shared` là thư viện Maven được các module sử dụng, không phải một HTTP service.

## Yêu cầu

- Java 21.
- Maven 3.9 trở lên.
- Node.js và npm.
- MariaDB.
- Docker Compose nếu muốn chạy RabbitMQ bằng cấu hình có sẵn.
- Tài khoản Cloudinary nếu sử dụng chức năng tải ảnh/video.

## Cấu hình backend

Mỗi module có file mẫu `src/main/resources/application.properties.example`. Tạo file `application.properties` tương ứng và điền cấu hình môi trường cục bộ; các file `application.properties` bị Git bỏ qua.

Ví dụ trên PowerShell:

```powershell
Get-ChildItem backend -Directory | ForEach-Object {
    $example = Join-Path $_.FullName 'src/main/resources/application.properties.example'
    $local = Join-Path $_.FullName 'src/main/resources/application.properties'
    if ((Test-Path $example) -and -not (Test-Path $local)) {
        Copy-Item $example $local
    }
}
```

Sau đó cập nhật thông tin database và các secret trong những file vừa tạo, hoặc cung cấp biến môi trường. Không commit mật khẩu, API key hay secret thật.

Cấu hình thường cần có:

- MariaDB URL, username và password cho `identity`, `premise`, `contract`, `payment`, `ticketandnotification`.
- `INTERNAL_GATEWAY_API_KEY` dùng chung giữa gateway và các module cần xác thực request nội bộ.
- `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` nếu bật upload media.
- SMTP credentials nếu dùng chức năng gửi email trong `contract`.
- Các URL service nếu các module không chạy trên cổng mặc định.

File `.example` của từng module là nguồn tham khảo chính xác cho tên biến môi trường và giá trị mặc định.

## Chạy backend

Khởi động MariaDB trước và đảm bảo database trong cấu hình đã tồn tại, sau đó mở terminal tại thư mục `backend`:

```powershell
cd backend
mvn spring-boot:run
```

Lệnh này chạy `BackendApplication`: đóng gói Maven reactor rồi khởi động gateway và các module ứng dụng thành những tiến trình riêng. Mặc định launcher cũng chạy hai ticket event worker. Dừng các tiến trình bằng `Ctrl+C` trong terminal chạy launcher.

Các cổng mặc định:

| Service | HTTPS | HTTP |
|---|---:|---:|
| Gateway | 7002 | 5116 |
| Identity | 7048 | 5143 |
| Premise | 7081 | 5038 |
| Contract | 7255 | 5218 |
| Ticket and notification | 7092 | 5000 |
| Payment | — | 5144 |

Gateway là điểm truy cập API cho frontend. Cấu hình URL nội bộ mặc định được khai báo trong `backend/gateway/src/main/resources/application.properties.example`.

Để thay đổi số ticket event worker do launcher chạy, đặt biến trước khi khởi động. Ví dụ:

```powershell
$env:TICKET_EVENTS_WORKER_PROCESSES = '3'
mvn spring-boot:run
```

Đặt `0` để tắt worker do launcher quản lý. Xóa biến trong terminal hiện tại bằng `Remove-Item Env:TICKET_EVENTS_WORKER_PROCESSES`.

## RabbitMQ

Khởi động broker từ thư mục gốc repository:

```powershell
docker compose -f backend/ticketandnotification/compose.yaml up -d rabbitmq
```

Management UI ở `http://localhost:15672`. Tài khoản mặc định cho môi trường phát triển là `myuser` / `secret`; có thể thay bằng `RABBITMQ_USERNAME` và `RABBITMQ_PASSWORD`. Cấu hình ứng dụng và broker phải dùng cùng thông tin đăng nhập.

Ticket tạo/cập nhật và notification được gán tới người nhận phát sự kiện sau khi transaction database commit. Các worker chạy độc lập cùng cạnh tranh xử lý queue `tickets.events.worker`; có thể tăng số tiến trình để quan sát phân phối tải. Log worker có các sự kiện `TICKET_EVENT_CONSUMED` và `NOTIFICATION_EVENT_CONSUMED`. Message lỗi được thử lại theo cấu hình và sau đó chuyển vào dead-letter queue. Chi tiết luồng và cách chạy worker thủ công nằm trong [README của ticketandnotification](backend/ticketandnotification/README.md).

## Chạy frontend

```powershell
cd Frontend
npm install
npm run dev
```

Vite chạy frontend HTTPS ở `https://localhost:8443`. Script `predev` tạo chứng chỉ phát triển. Mặc định frontend proxy `/api` và `/hubs` tới gateway `https://localhost:7002`, còn `/chatbot-api` tới chatbot `http://localhost:8000`.

Frontend đọc các biến `VITE_*` từ môi trường hoặc file `.env`; xem [Frontend/.env.example](Frontend/.env.example). Một số biến tùy chọn:

- `VITE_API_BASE_URL`: API base URL, mặc định `/api`.
- `VITE_CHATBOT_API_BASE_URL`: chatbot API base URL, mặc định `/chatbot-api/api`.
- `VITE_GOOGLE_CLIENT_ID`: Google Sign-In nếu được cấu hình.
- `GATEWAY_API_PROXY_TARGET`, `CHATBOT_API_PROXY_TARGET`: URL đích cho proxy của Vite.

Build frontend production:

```powershell
npm run build
```

## Chatbot

Chatbot là ứng dụng Python độc lập; API phát triển lắng nghe tại `http://localhost:8000` theo cấu hình mặc định của container. Vite có thể trỏ tới địa chỉ khác bằng `CHATBOT_API_PROXY_TARGET`. Tài liệu hiện có trong `chatbot/README.md` có thể chưa đồng bộ với cấu trúc frontend/backend của repo; hãy dùng cấu hình và mã nguồn hiện tại trong `chatbot/` làm căn cứ khi thiết lập dịch vụ này.

## Docker và triển khai AWS

Repository có Dockerfile cho frontend, chatbot và các backend service. Backend dùng chung `backend/Dockerfile`; build riêng image cho từng module để có thể triển khai và scale từng service độc lập. Build backend image từ **thư mục gốc repository** để Maven nhìn thấy toàn bộ reactor:

```powershell
docker build -f backend/Dockerfile --build-arg SERVICE=gateway -t property-manager/gateway:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=identity -t property-manager/identity:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=premise -t property-manager/premise:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=contract -t property-manager/contract:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=payment -t property-manager/payment:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=ticketandnotification -t property-manager/ticketandnotification:latest .
```

Image API lắng nghe HTTP tại cổng `8080`; TLS nên được kết thúc ở Application Load Balancer. Cấu hình URL giữa service bằng các biến `MODULE_*_URL` để gateway gọi các địa chỉ nội bộ do AWS service discovery cung cấp. Truyền database, RabbitMQ, Cloudinary, API key và các secret qua cấu hình runtime của ECS/Secrets Manager, không đưa vào Docker build arguments hoặc image.

Ticket consumer chạy thành task riêng từ cùng module:

```powershell
docker build -f backend/Dockerfile --build-arg SERVICE=ticketandnotification --build-arg PROCESS=worker -t property-manager/ticket-worker:latest .
```

Worker không mở HTTP port; đặt nhiều task worker để RabbitMQ phân phối message qua cùng queue. Không cần chạy backend `BackendApplication` launcher trong ECS vì launcher này dành cho môi trường phát triển, nơi các module và workers được khởi động trong cùng một máy.

Build frontend và chatbot image:

```powershell
docker build -f Frontend/Dockerfile -t property-manager/frontend:latest Frontend
docker build -f chatbot/Dockerfile -t property-manager/chatbot:latest chatbot
```

Frontend container lắng nghe cổng `8080`; đặt `GATEWAY_URL` và `CHATBOT_URL` thành URL nội bộ có thể truy cập từ container frontend. Push các image lên Amazon ECR rồi dùng ECS/Fargate cho các container; dùng dịch vụ managed phù hợp cho MariaDB và RabbitMQ thay vì lưu dữ liệu stateful trong container.

## Kiểm tra và build

Build toàn bộ backend mà không chạy service:

```powershell
mvn -f backend/pom.xml clean package
```

Chạy test backend:

```powershell
mvn -f backend/pom.xml test
```

Build frontend:

```powershell
cd Frontend
npm run build
```

## Một số lỗi cấu hình thường gặp

- **Không kết nối được database:** kiểm tra MariaDB đang chạy, database đã tồn tại và URL/user/password trong đúng module.
- **Gateway không gọi được service:** kiểm tra các URL `MODULE_*_URL`, API key nội bộ và cổng service.
- **RabbitMQ `ACCESS_REFUSED`:** kiểm tra username/password, quyền truy cập virtual host `/` và bảo đảm backend đang kết nối đúng broker.
- **Upload Cloudinary thất bại:** kiểm tra ba biến Cloudinary và quyền upload của tài khoản.
- **Frontend không gọi được API:** khởi động backend trước, kiểm tra gateway ở cổng 7002 và cấu hình proxy Vite.
