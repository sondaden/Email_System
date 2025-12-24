# 📧 Email System - Hướng dẫn Sử dụng

## 📋 Mục lục

1. [Giới thiệu](#giới-thiệu)
2. [Yêu cầu hệ thống](#yêu-cầu-hệ-thống)
3. [Cài đặt và Chạy](#cài-đặt-và-chạy)
4. [Cấu trúc Project](#cấu-trúc-project)
5. [API Documentation](#api-documentation)
6. [Hướng dẫn Sử dụng](#hướng-dẫn-sử-dụng)
7. [Troubleshooting](#troubleshooting)

---

## 🎯 Giới thiệu

Email System là một hệ thống email hoàn chỉnh được xây dựng theo kiến trúc SOA (Service-Oriented Architecture) với các tính năng:

- ✅ **Xác thực & Phân quyền**: JWT-based authentication
- ✅ **Gửi/Nhận Email**: Quản lý inbox, sent, spam
- ✅ **Mã hóa End-to-End**: AES-256 cho nội dung, RSA-2048 cho chữ ký số
- ✅ **Phát hiện Spam bằng AI**: Naive Bayes + TF-IDF
- ✅ **Chữ ký số**: Xác thực nguồn gốc email
- ✅ **Giao diện hiện đại**: VueJS 3 + TailwindCSS

---

## ⚙️ Yêu cầu Hệ thống

### Phát triển (Development)
- **Java**: JDK 17+
- **Maven**: 3.6+
- **Node.js**: 18+
- **Python**: 3.9+ (cho AI Service)
- **MySQL**: 8.0+ (hoặc H2 cho development)

### Docker (Production)
- **Docker**: 20.10+
- **Docker Compose**: 2.0+

---

## 🚀 Cài đặt và Chạy

### Cách 1: Chạy bằng Docker (Khuyên dùng)

```bash
# Clone project
cd emailsystem

# Chạy tất cả services
docker-compose up --build

# Hoặc chạy bằng script
./start.sh      # Linux/Mac
start.bat       # Windows
```

### Cách 2: Chạy thủ công (Development)

#### Backend (Spring Boot)
```bash
cd emailsystem
mvn clean install
mvn spring-boot:run
```

#### AI Service (Python)
```bash
cd ai-service
pip install -r requirements.txt
python -m nltk.downloader punkt stopwords
uvicorn main:app --reload --port 8000
```

#### Frontend (VueJS)
```bash
cd frontend
npm install
npm run dev
```

---

## 📂 Cấu trúc Project

```
emailsystem/
├── docs/                           # Tài liệu
│   ├── architecture.md             # Kiến trúc hệ thống
│   └── api-spec.yaml               # OpenAPI specification
├── src/main/java/sonnhuynhh/email_system/
│   ├── config/                     # Cấu hình
│   ├── controller/                 # REST Controllers
│   ├── service/                    # Business Logic
│   ├── repository/                 # Data Access
│   ├── model/                      # Entity classes
│   ├── dto/                        # Data Transfer Objects
│   ├── security/                   # JWT & Security
│   └── exception/                  # Exception handling
├── ai-service/                     # Python AI Service
│   ├── main.py                     # FastAPI app
│   ├── spam_detector.py            # ML Model
│   └── requirements.txt
├── frontend/                       # VueJS Frontend
│   ├── src/
│   │   ├── pages/                  # Vue pages
│   │   ├── stores/                 # Pinia stores
│   │   └── api/                    # API client
│   └── package.json
├── docker-compose.yml              # Docker orchestration
├── Dockerfile                      # Backend Dockerfile
└── pom.xml                         # Maven configuration
```

---

## 📡 API Documentation

### Base URL
- **Development**: `http://localhost:8080/api`
- **AI Service**: `http://localhost:8000/api`

### Authentication APIs

| Method | Endpoint | Mô tả |
|--------|----------|-------|
| POST | `/auth/register` | Đăng ký tài khoản |
| POST | `/auth/login` | Đăng nhập |
| GET | `/auth/me` | Lấy thông tin user |

### Mail APIs

| Method | Endpoint | Mô tả |
|--------|----------|-------|
| POST | `/mails/send` | Gửi email mới |
| GET | `/mails/inbox` | Lấy inbox |
| GET | `/mails/sent` | Lấy mail đã gửi |
| GET | `/mails/spam` | Lấy mail spam |
| GET | `/mails/{id}` | Chi tiết mail |
| PUT | `/mails/{id}/read` | Đánh dấu đã đọc |
| DELETE | `/mails/{id}` | Xóa mail |

### Crypto APIs

| Method | Endpoint | Mô tả |
|--------|----------|-------|
| POST | `/crypto/encrypt` | Mã hóa nội dung |
| POST | `/crypto/decrypt` | Giải mã nội dung |
| POST | `/crypto/sign` | Ký số |
| POST | `/crypto/verify` | Xác thực chữ ký |

### Spam Detection APIs (AI Service)

| Method | Endpoint | Mô tả |
|--------|----------|-------|
| POST | `/spam/check` | Kiểm tra spam |
| GET | `/spam/metrics` | Độ chính xác model |

---

## 📖 Hướng dẫn Sử dụng

### 1. Đăng ký / Đăng nhập

```
URL: http://localhost:5173/login
Test accounts:
- john@example.com / password123
- jane@example.com / password123
```

### 2. Gửi Email

1. Click nút **Compose**
2. Nhập địa chỉ email người nhận
3. Nhập tiêu đề và nội dung
4. (Tùy chọn) Tick **Encrypt message** để mã hóa
5. Click **Send**

### 3. Đọc Email

1. Vào **Inbox** để xem mail đến
2. Click vào mail để xem chi tiết
3. Kiểm tra **Security Information** để xem:
   - Chữ ký số hợp lệ hay không
   - Email có được mã hóa không
   - Spam score

### 4. Quản lý Spam

- Mail spam tự động được phân loại vào thư mục **Spam**
- Spam score hiển thị % khả năng là spam
- Email spam được đánh dấu màu đỏ

---

## 🔧 Troubleshooting

### Lỗi kết nối Database
```bash
# Kiểm tra MySQL đang chạy
docker-compose logs db

# Restart database
docker-compose restart db
```

### Lỗi AI Service không khả dụng
```bash
# Kiểm tra AI service
curl http://localhost:8000/health

# Restart AI service
docker-compose restart ai-service
```

### Lỗi CORS
- Đảm bảo frontend đang chạy trên port 5173
- Kiểm tra CorsConfig.java

### Lỗi JWT
- Token hết hạn sau 24 giờ
- Đăng xuất và đăng nhập lại

---

## 📊 Ports Summary

| Service | Port | URL |
|---------|------|-----|
| Frontend | 5173 | http://localhost:5173 |
| Backend | 8080 | http://localhost:8080/api |
| AI Service | 8000 | http://localhost:8000 |
| MySQL | 3306 | localhost:3306 |
| H2 Console | 8080 | http://localhost:8080/api/h2-console |
| Swagger UI | 8080 | http://localhost:8080/api/swagger-ui.html |

---

## 📧 Liên hệ

- **Author**: SonNhuynhh
- **Email**: sonnhuynhh@example.com

---

*Tài liệu được tạo tự động bởi Email System*
