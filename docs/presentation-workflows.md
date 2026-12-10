# Sơ đồ trình bày Property Manager

Tài liệu này tóm tắt các luồng màn hình và nghiệp vụ chính của project. Có thể mở bằng VS Code hoặc GitHub để xem sơ đồ Mermaid.

## 1. Screen-flow theo vai trò

```mermaid
%%{init: {"theme":"base","themeVariables":{"primaryColor":"#eef2ff","primaryTextColor":"#172554","primaryBorderColor":"#6366f1","lineColor":"#64748b","secondaryColor":"#ecfeff","tertiaryColor":"#f8fafc","fontFamily":"Inter, Segoe UI, sans-serif"}}}%%
flowchart TD
    Start([Bắt đầu]) --> Home[Trang chủ]
    Home --> Choice{Đăng nhập?}
    Choice -->|Chưa| Public[Tra cứu mặt bằng<br/>Tư vấn · Chatbot]
    Choice -->|Rồi| Login[Đăng nhập / Đăng ký]
    Login --> Auth{Identity<br/>xác thực token}
    Auth -->|Không hợp lệ| Home
    Auth -->|Hợp lệ| Role{Role + permission}

    Role -->|Admin / Manager| Manager[Workspace quản lý]
    Role -->|Employee / Inspector| Staff[Workspace nhân viên]
    Role -->|Customer| Customer[Workspace khách thuê]

    subgraph ManagerPages[Quản trị hệ thống]
        direction LR
        M1[Tổng quan<br/>Thống kê]
        M2[Mặt bằng<br/>Sản phẩm]
        M3[Hợp đồng<br/>Hóa đơn]
        M4[Vi phạm<br/>Ticket]
        M5[Tài khoản<br/>Thông báo]
    end
    Manager --> M1
    Manager --> M2
    Manager --> M3
    Manager --> M4
    Manager --> M5

    Staff --> StaffPages[Chức năng theo quyền<br/>được cấp]

    subgraph CustomerPages[Khách thuê]
        direction LR
        C1[Hợp đồng của tôi]
        C2[Hóa đơn<br/>Thanh toán]
        C3[Ticket<br/>Thông báo]
    end
    Customer --> C1
    Customer --> C2
    Customer --> C3
    C1 --> Sign[Ký hợp đồng<br/>CONTRACT_SIGN]
    C1 --> Cancel[Hủy hợp đồng<br/>CONTRACT_CANCEL]

    classDef startEnd fill:#0f172a,color:#fff,stroke:#0f172a,stroke-width:2px
    classDef public fill:#ecfeff,color:#155e75,stroke:#06b6d4,stroke-width:1.5px
    classDef decision fill:#fff7ed,color:#9a3412,stroke:#fb923c,stroke-width:2px
    classDef identity fill:#eef2ff,color:#312e81,stroke:#6366f1,stroke-width:2px
    classDef admin fill:#eff6ff,color:#1e40af,stroke:#3b82f6
    classDef staff fill:#f1f5f9,color:#334155,stroke:#64748b
    classDef customer fill:#f0fdf4,color:#166534,stroke:#22c55e
    class Start startEnd
    class Home,Public public
    class Choice,Auth,Role decision
    class Login identity
    class Manager,M1,M2,M3,M4,M5 admin
    class Staff,StaffPages staff
    class Customer,C1,C2,C3,Sign,Cancel customer
    style ManagerPages fill:#eff6ff,stroke:#93c5fd,stroke-width:1px
    style CustomerPages fill:#f0fdf4,stroke:#86efac,stroke-width:1px
```

Các mục trong workspace được lọc theo role và permission. Admin/Manager thường có trang quản lý rộng hơn; Customer chỉ thao tác trên dữ liệu thuộc tài khoản của mình. Màn hình hợp đồng của khách có thao tác ký/hủy riêng cho trạng thái **Chờ ký**, không cần quyền `CONTRACT_UPDATE`.

## 2. Kiến trúc runtime

```mermaid
%%{init: {"theme":"base","themeVariables":{"primaryColor":"#eef2ff","primaryTextColor":"#172554","primaryBorderColor":"#6366f1","lineColor":"#64748b","secondaryColor":"#ecfeff","tertiaryColor":"#f8fafc","fontFamily":"Inter, Segoe UI, sans-serif"}}}%%
flowchart LR
    Client([Người dùng]) --> Browser[React frontend<br/>HTTPS 8443]

    subgraph App[Ứng dụng]
        direction LR
        Browser -->|API / WebSocket| Gateway[Gateway<br/>Spring Boot]
        Browser -.->|Chat proxy| Bot[Chatbot<br/>Python]
    end

    subgraph Services[Backend services]
        direction TB
        Identity[Identity<br/>Auth · Roles · Profiles]
        Premise[Premise<br/>Mặt bằng · Sản phẩm]
        Contract[Contract<br/>Hợp đồng · Tài chính]
        Payment[Payment<br/>VNPAY · Outbox]
        Tickets[Ticket & Notification]
    end

    Gateway -->|Xác thực token| Identity
    Gateway -->|Route theo API| Premise
    Gateway -->|Route theo API| Contract
    Gateway -->|Route theo API| Payment
    Gateway -->|Route theo API| Tickets

    subgraph Data[Persistence và tích hợp]
        direction TB
        DB[(MariaDB)]
        Cloudinary[(Cloudinary media)]
        VNPay[VNPay gateway]
        Rabbit[(RabbitMQ)]
    end

    Identity --> DB
    Premise --> DB
    Contract --> DB
    Payment --> DB
    Tickets --> DB
    Identity -.-> Cloudinary
    Premise -.-> Cloudinary
    Tickets -.-> Cloudinary
    Tickets -.->|Ticket events| Rabbit
    Contract -->|Đồng bộ trạng thái| Premise
    Contract -->|Tạo checkout / tra kết quả| Payment
    Payment <-->|IPN + browser return| VNPay
    Premise -.->|Cache invalidation| Bot

    classDef client fill:#0f172a,color:#fff,stroke:#0f172a,stroke-width:2px
    classDef app fill:#eef2ff,color:#312e81,stroke:#6366f1,stroke-width:2px
    classDef service fill:#eff6ff,color:#1e3a8a,stroke:#60a5fa,stroke-width:1.5px
    classDef data fill:#ecfeff,color:#155e75,stroke:#06b6d4,stroke-width:1.5px
    class Client client
    class Browser,Gateway,Bot app
    class Identity,Premise,Contract,Payment,Tickets service
    class DB,Cloudinary,VNPay,Rabbit data
    style App fill:#f8fafc,stroke:#cbd5e1,stroke-width:1px
    style Services fill:#f8fafc,stroke:#cbd5e1,stroke-width:1px
    style Data fill:#f8fafc,stroke:#cbd5e1,stroke-width:1px
```

Frontend đi qua Gateway cho API nghiệp vụ; Gateway xác thực access token với Identity, áp dụng luật phân quyền theo endpoint rồi chuyển request đến service sở hữu API. Chatbot được proxy riêng. Khi chạy local, Vite mặc định proxy chatbot tới `localhost:8001`; image chatbot lắng nghe cổng `8000`. Cần cấu hình URL phù hợp với môi trường.

## 3. Luồng hợp đồng và mặt bằng

```mermaid
%%{init: {"theme":"base","themeVariables":{"primaryColor":"#eef2ff","primaryTextColor":"#172554","primaryBorderColor":"#6366f1","lineColor":"#64748b","fontFamily":"Inter, Segoe UI, sans-serif"}}}%%
stateDiagram-v2
    direction LR
    [*] --> PendingApproval: Tạo hợp đồng
    PendingApproval --> PendingSignature: Duyệt
    PendingApproval --> Canceled: Hủy trước khi ký
    PendingSignature --> Signed: Khách ký · CONTRACT_SIGN
    PendingSignature --> Canceled: Khách hủy · CONTRACT_CANCEL
    Signed --> Expired: Đến ngày hoàn trả
    Signed --> Terminated: Chấm dứt
    Canceled --> [*]
    Expired --> [*]
    Terminated --> [*]
    classDef waiting fill:#fff7ed,color:#9a3412,stroke:#fb923c,stroke-width:2px
    classDef active fill:#eff6ff,color:#1e40af,stroke:#3b82f6,stroke-width:2px
    classDef ended fill:#f1f5f9,color:#475569,stroke:#94a3b8,stroke-width:1.5px
    class PendingApproval,PendingSignature waiting
    class Signed active
    class Canceled,Expired,Terminated ended
```

Contract gọi Premise để gán mặt bằng khi tạo hợp đồng và đồng bộ trạng thái khi hợp đồng thay đổi. Khi hợp đồng kết thúc, Premise chỉ đưa mặt bằng về `Available` nếu không còn hợp đồng khác đang chờ hoặc đã ký; sau đó yêu cầu chatbot làm mới cache mặt bằng.

## 4. Luồng thanh toán hóa đơn

```mermaid
%%{init: {"theme":"base","sequence":{"actorMargin":45,"messageMargin":36,"noteMargin":14,"mirrorActors":false},"themeVariables":{"actorBkg":"#eef2ff","actorBorder":"#6366f1","actorTextColor":"#172554","signalColor":"#475569","signalTextColor":"#334155","noteBkgColor":"#fff7ed","noteBorderColor":"#fb923c","activationBkgColor":"#dbeafe","activationBorderColor":"#3b82f6","fontFamily":"Inter, Segoe UI, sans-serif"}}}%%
sequenceDiagram
    autonumber
    actor Customer as Khách thuê
    participant FE as Frontend
    participant GW as Gateway
    participant Contract as Contract
    participant Payment as Payment
    participant VNPay as VNPay
    participant DB as MariaDB

    Customer->>FE: Chọn thanh toán hóa đơn
    FE->>GW: Yêu cầu checkout URL
    GW->>Contract: Chuyển request đã xác thực
    Contract->>Contract: Kiểm tra chủ hợp đồng và số tiền
    Contract->>Payment: Tạo payment URL
    Payment->>DB: Lưu giao dịch Pending
    Payment-->>Contract: Trả payment URL
    Contract-->>FE: Trả URL qua Gateway
    FE-->>VNPay: Chuyển khách tới trang thanh toán

    par Kênh server-to-server
        VNPay->>Payment: IPN có chữ ký
        Payment->>Payment: Kiểm tra chữ ký, số tiền, trạng thái
        Payment->>DB: Cập nhật giao dịch + ghi outbox
    and Kênh trình duyệt
        VNPay-->>FE: Redirect về Payment return URL
        FE->>Payment: Gọi browser return
        Payment-->>FE: Redirect về Contract result URL
        FE->>GW: Mở trang kết quả kèm txnRef
        GW->>Contract: Chuyển callback
    end

    Contract->>Payment: Đọc kết quả đã xác nhận
    Payment->>DB: Đọc giao dịch thành công
    Payment-->>Contract: Receipt data
    Contract->>DB: Đánh dấu invoice Paid, tạo receipt
    Contract-->>FE: Hiển thị kết quả thanh toán
```

IPN là kênh xác nhận giao dịch phía server; browser return không thay thế xác nhận IPN. Payment có sweeper để chuyển giao dịch Pending quá hạn sang Expired.

## 5. Luồng ticket và RabbitMQ

```mermaid
%%{init: {"theme":"base","sequence":{"actorMargin":45,"messageMargin":34,"noteMargin":14,"mirrorActors":false},"themeVariables":{"actorBkg":"#eef2ff","actorBorder":"#6366f1","actorTextColor":"#172554","signalColor":"#475569","signalTextColor":"#334155","noteBkgColor":"#ecfeff","noteBorderColor":"#06b6d4","activationBkgColor":"#dbeafe","activationBorderColor":"#3b82f6","fontFamily":"Inter, Segoe UI, sans-serif"}}}%%
sequenceDiagram
    autonumber
    actor User as Người dùng
    participant FE as Frontend
    participant GW as Gateway
    participant TN as Ticket and notification
    participant DB as MariaDB
    participant MQ as RabbitMQ
    participant W1 as Worker A
    participant W2 as Worker B

    User->>FE: Tạo ticket kèm ảnh/video
    FE->>GW: Gửi ticket
    GW->>GW: Xác thực token + kiểm quyền
    GW->>TN: Chuyển request
    TN->>DB: Lưu ticket và media URL
    Note over TN,DB: Chỉ publish sau khi transaction commit
    TN-)MQ: Ticket lifecycle event
    MQ->>W1: Giao message cho một consumer
    Note over W1,W2: Worker cùng cạnh tranh queue;<br/>message không broadcast cho cả hai
    W1->>W1: Quan sát / ghi log event
```

Các worker cùng cạnh tranh đọc queue `tickets.events.worker`: mỗi message được giao cho một worker, không broadcast cho tất cả. Notification realtime và RabbitMQ notification event phát sinh khi notification có recipient. Worker hiện chủ yếu tiêu thụ event để quan sát và ghi log; chưa thay thế nghiệp vụ gửi email.

## 6. Ghi chú khi thuyết trình

- Mỗi backend module là một Spring Boot service riêng; `shared` là thư viện dùng chung.
- Backend launcher chạy các service thành process riêng trong môi trường phát triển. Trên AWS có thể triển khai mỗi module và worker thành task/container độc lập.
- Ảnh đại diện, ảnh mặt bằng và ảnh/video ticket được lưu bằng Cloudinary; database giữ URL media.
- Tạo notification cần cả notification record và recipient record. Luồng ký/hủy hợp đồng hiện chưa tự tạo notification; enum loại notification không tự phát sinh dữ liệu.
- Cổng local được ghi trong `application.properties.example` của từng module; URL liên service cần đổi theo service discovery khi chạy container/AWS.
