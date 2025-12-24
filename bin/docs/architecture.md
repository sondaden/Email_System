# 📧 Email System - Tài liệu Kiến trúc Hệ thống

## 1. Tổng quan

Hệ thống Email được xây dựng theo kiến trúc **SOA (Service-Oriented Architecture)** với 4 service chính:

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         FRONTEND (VueJS 3 + Tailwind)                    │
│                     http://localhost:5173                                │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                    SPRING BOOT BACKEND (Port 8080)                       │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────────┐ │
│  │ Auth        │  │ Mail        │  │ Crypto      │  │ AI Integration  │ │
│  │ Controller  │  │ Controller  │  │ Controller  │  │ (Calls Python)  │ │
│  └─────────────┘  └─────────────┘  └─────────────┘  └─────────────────┘ │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐                      │
│  │ Auth        │  │ Mail        │  │ Crypto      │                      │
│  │ Service     │  │ Service     │  │ Service     │                      │
│  └─────────────┘  └─────────────┘  └─────────────┘                      │
│  ┌──────────────────────────────────────────────────────────────────┐   │
│  │                    Repository Layer (JPA)                         │   │
│  └──────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
              ┌─────────────────────┼─────────────────────┐
              ▼                     ▼                     ▼
    ┌─────────────────┐   ┌─────────────────┐   ┌─────────────────┐
    │   MySQL DB      │   │  AI Service     │   │  File Storage   │
    │   Port 3306     │   │  (FastAPI)      │   │  (Attachments)  │
    │                 │   │  Port 8000      │   │                 │
    └─────────────────┘   └─────────────────┘   └─────────────────┘
```

## 2. Cấu trúc Package

```
src/main/java/sonnhuynhh/email_system/
├── EmailsytemApplication.java          # Main application
├── config/
│   ├── SecurityConfig.java             # Spring Security + JWT
│   ├── CorsConfig.java                 # CORS configuration
│   └── SwaggerConfig.java              # API documentation
├── controller/
│   ├── AuthController.java             # /api/auth/*
│   ├── MailController.java             # /api/mails/*
│   └── CryptoController.java           # /api/crypto/*
├── service/
│   ├── AuthService.java
│   ├── MailService.java
│   ├── CryptoService.java
│   ├── JwtService.java
│   └── SpamDetectionService.java       # Gọi AI Service
├── repository/
│   ├── UserRepository.java
│   └── MailRepository.java
├── model/
│   ├── User.java
│   ├── Mail.java
│   └── enums/
│       └── MailStatus.java
├── dto/
│   ├── request/
│   │   ├── LoginRequest.java
│   │   ├── RegisterRequest.java
│   │   ├── SendMailRequest.java
│   │   ├── EncryptRequest.java
│   │   └── DecryptRequest.java
│   └── response/
│       ├── AuthResponse.java
│       ├── MailResponse.java
│       ├── SpamCheckResponse.java
│       └── ApiResponse.java
├── security/
│   ├── JwtAuthenticationFilter.java
│   └── UserDetailsServiceImpl.java
└── exception/
    ├── GlobalExceptionHandler.java
    ├── UserNotFoundException.java
    └── InvalidTokenException.java
```

## 3. Database Schema (ERD)

### 3.1 Bảng Users
```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100),
    public_key TEXT,
    private_key_encrypted TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE
);
```

### 3.2 Bảng Mails
```sql
CREATE TABLE mails (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NOT NULL,
    subject VARCHAR(500),
    body_encrypted TEXT,
    body_plain TEXT,
    signature TEXT,
    spam_score DOUBLE DEFAULT 0.0,
    is_spam BOOLEAN DEFAULT FALSE,
    is_read BOOLEAN DEFAULT FALSE,
    is_deleted BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sender_id) REFERENCES users(id),
    FOREIGN KEY (receiver_id) REFERENCES users(id)
);
```

### 3.3 Bảng Attachments
```sql
CREATE TABLE attachments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mail_id BIGINT NOT NULL,
    file_name VARCHAR(255),
    file_path VARCHAR(500),
    file_size BIGINT,
    content_type VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (mail_id) REFERENCES mails(id) ON DELETE CASCADE
);
```

## 4. API Specification

### 4.1 Auth Service APIs

| Method | Endpoint | Mô tả | Request Body | Response |
|--------|----------|-------|--------------|----------|
| POST | `/api/auth/register` | Đăng ký tài khoản | `{email, password, fullName}` | `{token, user}` |
| POST | `/api/auth/login` | Đăng nhập | `{email, password}` | `{token, user}` |
| GET | `/api/auth/me` | Lấy thông tin user | - | `{user}` |
| POST | `/api/auth/refresh` | Refresh token | `{refreshToken}` | `{token}` |
| POST | `/api/auth/logout` | Đăng xuất | - | `{message}` |

### 4.2 Mail Service APIs

| Method | Endpoint | Mô tả | Request Body | Response |
|--------|----------|-------|--------------|----------|
| POST | `/api/mails/send` | Gửi mail | `{to, subject, body}` | `{mail}` |
| GET | `/api/mails/inbox` | Lấy hộp thư đến | - | `[{mail}]` |
| GET | `/api/mails/sent` | Lấy thư đã gửi | - | `[{mail}]` |
| GET | `/api/mails/spam` | Lấy thư spam | - | `[{mail}]` |
| GET | `/api/mails/{id}` | Chi tiết mail | - | `{mail}` |
| PUT | `/api/mails/{id}/read` | Đánh dấu đã đọc | - | `{mail}` |
| DELETE | `/api/mails/{id}` | Xóa mail | - | `{message}` |

### 4.3 Crypto Service APIs

| Method | Endpoint | Mô tả | Request Body | Response |
|--------|----------|-------|--------------|----------|
| POST | `/api/crypto/encrypt` | Mã hóa nội dung | `{content}` | `{encrypted}` |
| POST | `/api/crypto/decrypt` | Giải mã nội dung | `{encrypted}` | `{content}` |
| POST | `/api/crypto/sign` | Ký số | `{content}` | `{signature}` |
| POST | `/api/crypto/verify` | Xác thực chữ ký | `{content, signature}` | `{valid}` |
| POST | `/api/crypto/generate-keys` | Tạo cặp khóa | - | `{publicKey, privateKey}` |

### 4.4 AI Service APIs (Python FastAPI)

| Method | Endpoint | Mô tả | Request Body | Response |
|--------|----------|-------|--------------|----------|
| POST | `/api/spam/check` | Kiểm tra spam | `{subject, body}` | `{isSpam, spamScore}` |
| POST | `/api/spam/train` | Huấn luyện lại | `{data}` | `{message}` |
| GET | `/api/spam/metrics` | Độ chính xác | - | `{accuracy, precision, recall}` |

## 5. Luồng hoạt động chính

### 5.1 Luồng Gửi Mail
```
1. User soạn mail → Frontend
2. Frontend gọi POST /api/mails/send
3. Mail Service:
   a. Gọi Crypto Service để mã hóa body
   b. Gọi Crypto Service để ký số
   c. Gọi AI Service để kiểm tra spam
   d. Lưu mail vào database
4. Trả về kết quả cho Frontend
```

### 5.2 Luồng Đọc Mail
```
1. User click vào mail → Frontend
2. Frontend gọi GET /api/mails/{id}
3. Mail Service:
   a. Lấy mail từ database
   b. Gọi Crypto Service để giải mã body
   c. Gọi Crypto Service để xác thực chữ ký
   d. Đánh dấu đã đọc
4. Trả về mail đã giải mã cho Frontend
```

## 6. Công nghệ sử dụng

| Layer | Công nghệ |
|-------|-----------|
| Frontend | VueJS 3, Tailwind CSS, Axios, Pinia |
| Backend | Spring Boot 3.x, Spring Security, Spring Data JPA |
| AI | Python 3.x, FastAPI, Scikit-learn, NLTK |
| Database | MySQL 8.x |
| Security | JWT, BCrypt, AES-256, RSA-2048 |
| DevOps | Docker, Docker Compose |

## 7. Cổng mạng

| Service | Port |
|---------|------|
| Frontend (Vue) | 5173 |
| Backend (Spring Boot) | 8080 |
| AI Service (FastAPI) | 8000 |
| MySQL | 3306 |

---

*Tài liệu này được tạo bởi System Architect Agent*
