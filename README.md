# Property Manager

Hệ thống quản lý mặt bằng trung tâm thương mại, hợp đồng thuê, hóa đơn, thanh toán, ticket hỗ trợ và thông báo. Repository gồm frontend React, backend Java Spring Boot theo module và chatbot tư vấn mặt bằng Java/Spring AI.

## Công nghệ

- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS.
- **Backend:** Java 21, Spring Boot 4, Maven, Spring Data JPA.
- **Dữ liệu:** MariaDB.
- **Tích hợp:** RabbitMQ cho sự kiện ticket/thông báo; Cloudinary để lưu ảnh và video.
- **Chatbot tư vấn mặt bằng:** module Java Spring Boot và Spring AI trong `backend/chatbot`, chạy với profile `chatbot`.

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
│   ├── chatbot/              # Chatbot tư vấn mặt bằng (Spring AI + Gemini)
│   └── ticketandnotification/ # Ticket, thông báo và RabbitMQ
└── chatbot/                  # Mã SmartDocs Python, không chạy chatbot tư vấn mặt bằng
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
| Chatbot | — | 8001 |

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

Vite chạy frontend HTTPS ở `https://localhost:8443`. Script `predev` tạo chứng chỉ phát triển. Mặc định frontend proxy `/api` và `/hubs` tới gateway `https://localhost:7002`, còn `/chatbot-api` tới chatbot Java `http://localhost:8001`.

Frontend đọc các biến `VITE_*` từ môi trường hoặc file `.env`; xem [Frontend/.env.example](Frontend/.env.example). Một số biến tùy chọn:

- `VITE_API_BASE_URL`: API base URL, mặc định `/api`.
- `VITE_CHATBOT_API_BASE_URL`: chatbot API base URL, mặc định `/chatbot-api/api`.
- `VITE_GOOGLE_CLIENT_ID`: Google Sign-In nếu được cấu hình.
- `GATEWAY_API_PROXY_TARGET`, `CHATBOT_API_PROXY_TARGET`: URL đích cho proxy của Vite.

Build frontend production:

```powershell
npm run build
```

## Chatbot tư vấn mặt bằng

API mà widget frontend sử dụng hiện chạy bằng module `backend/chatbot` (Java 21, Spring AI 2.0.1, Gemini chat + embeddings) với profile riêng `chatbot`. Các routes `/api/conversations/` và `/api/conversations/{id}/messages/` giữ nguyên hợp đồng cũ. Premise service đẩy snapshot đầy đủ các mặt bằng `Available` vào cache chatbot khi khởi động và sau mỗi thay đổi đã commit; snapshot mới thay thế cache cũ để cả trường hợp mặt bằng không còn hợp lệ cũng được loại bỏ. Chatbot tiền tính embedding nền sau mỗi lần cache được thay thế và tái sử dụng vector giữa các câu hỏi. Câu hỏi thông thường chỉ đưa tối đa 5 mặt bằng phù hợp vào prompt; yêu cầu liệt kê, đếm hoặc tính tổng đưa toàn bộ premise đã cache vào context. Bearer token vẫn được xác minh qua Identity; hội thoại được phân tách theo account. Dữ liệu hội thoại dùng các bảng `conversations` và `messages` hiện có trong MariaDB, mặc định database `py_smartdocs`.

Launcher backend sẽ khởi động chatbot profile trên cổng `8001`. Có thể chạy độc lập từ repository root:

```powershell
$env:DB_HOST = 'localhost'
$env:DB_NAME = 'py_smartdocs'
$env:DB_USER = 'root'
$env:DB_PASSWORD = '<database-password>'
$env:INTERNAL_GATEWAY_API_KEY = '<shared-internal-key>'
$env:GEMINI_API_KEY = '<Gemini-API-key>'
$env:IDENTITY_INTERNAL_AUTHORIZATION_URL = 'http://localhost:5143/internal/auth/authorize'
mvn -f backend/chatbot/pom.xml spring-boot:run -Dspring-boot.run.profiles=chatbot
```

`GEMINI_API_KEY` (hoặc `GEMINI_API`) chỉ được cung cấp qua môi trường/secret manager; không đưa key vào properties, image hay source. Model có thể đổi bằng `GEMINI_MODEL` và `GEMINI_EMBEDDING_MODEL`. Profile cấu hình DB, Gemini và Identity nằm tại `backend/chatbot/src/main/resources/application-chatbot.properties`; module không tự tạo hoặc migrate bảng, nên triển khai trên schema chatbot hiện có. Đặt `CHATBOT_BASE_URL` cho module `premise` nếu service không truy cập chatbot qua `http://localhost:8001`. Trong Docker, container vẫn lắng nghe `PORT=8080`.

Thư mục `chatbot/` vẫn giữ mã Python cho SmartDocs/document-ingestion, cùng code Django cũ cho conversations/auth/RAG và Dockerfile Python. Các phần này không được gọi bởi frontend proxy hoặc khởi động bởi backend launcher; Dockerfile Python không còn nằm trong hướng dẫn build/deploy chatbot chính. Vì chúng vẫn ở trong Django app cũ, nếu tự chạy thủ công thì app đó vẫn có thể expose các API cũ. `CHATBOT_API_PROXY_TARGET` vẫn có thể đổi đích Vite trong môi trường phát triển.

## Docker và triển khai AWS

Repository có Dockerfile cho frontend, chatbot và các backend service. Backend dùng chung `backend/Dockerfile`; build riêng image cho từng module để có thể triển khai và scale từng service độc lập. Build backend image từ **thư mục gốc repository** để Maven nhìn thấy toàn bộ reactor:

```powershell
docker build -f backend/Dockerfile --build-arg SERVICE=gateway -t property-manager/gateway:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=identity -t property-manager/identity:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=premise -t property-manager/premise:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=contract -t property-manager/contract:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=payment -t property-manager/payment:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=ticketandnotification -t property-manager/ticketandnotification:latest .
docker build -f backend/Dockerfile --build-arg SERVICE=chatbot -t property-manager/chatbot:latest .
```

Image API lắng nghe HTTP tại cổng `8080`; TLS nên được kết thúc ở Application Load Balancer. Cấu hình URL giữa service bằng các biến `MODULE_*_URL` để gateway gọi các địa chỉ nội bộ do AWS service discovery cung cấp. Truyền database, RabbitMQ, Cloudinary, API key và các secret qua cấu hình runtime của ECS/Secrets Manager, không đưa vào Docker build arguments hoặc image.

Ticket consumer chạy thành task riêng từ cùng module:

```powershell
docker build -f backend/Dockerfile --build-arg SERVICE=ticketandnotification --build-arg PROCESS=worker -t property-manager/ticket-worker:latest .
```

Worker không mở HTTP port; đặt nhiều task worker để RabbitMQ phân phối message qua cùng queue. Không cần chạy backend `BackendApplication` launcher trong ECS vì launcher này dành cho môi trường phát triển, nơi các module và workers được khởi động trong cùng một máy.

Build frontend image:

```powershell
docker build -f Frontend/Dockerfile -t property-manager/frontend:latest Frontend
```

Frontend và backend service containers lắng nghe HTTP tại cổng `8080`; chatbot dùng cùng Dockerfile backend nhưng được build với `SERVICE=chatbot` để bật riêng profile `chatbot`. Đặt `GATEWAY_URL` và `CHATBOT_URL` của frontend thành URL nội bộ tương ứng; cấu hình chatbot với `DB_*`, `GEMINI_API_KEY`, `INTERNAL_GATEWAY_API_KEY` và `IDENTITY_INTERNAL_AUTHORIZATION_URL` thông qua ECS/Secrets Manager. Push các image lên Amazon ECR rồi dùng ECS/Fargate; dùng dịch vụ managed cho MariaDB và RabbitMQ. Python SmartDocs ingestion được giữ trong source `chatbot/` nhưng không thuộc chatbot runtime Java này.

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
