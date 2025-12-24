# 📧 Email System - Test Report

## 1. Test Scenarios

### 1.1 Authentication Tests

| Test ID | Test Case | Expected Result | Status |
|---------|-----------|-----------------|--------|
| AUTH-001 | Register new user | User created, JWT returned | 🔵 Ready |
| AUTH-002 | Register duplicate email | 409 Conflict error | 🔵 Ready |
| AUTH-003 | Login with valid credentials | JWT token returned | 🔵 Ready |
| AUTH-004 | Login with invalid password | 401 Unauthorized | 🔵 Ready |
| AUTH-005 | Login with non-existent email | 404 Not Found | 🔵 Ready |
| AUTH-006 | Access protected route without token | 401 Unauthorized | 🔵 Ready |
| AUTH-007 | Access protected route with valid token | Success | 🔵 Ready |
| AUTH-008 | Access route with expired token | 401 Unauthorized | 🔵 Ready |

### 1.2 Mail Service Tests

| Test ID | Test Case | Expected Result | Status |
|---------|-----------|-----------------|--------|
| MAIL-001 | Send email to existing user | Email sent, returned MailResponse | 🔵 Ready |
| MAIL-002 | Send email to non-existent user | 404 Not Found | 🔵 Ready |
| MAIL-003 | Get inbox emails | List of received emails | 🔵 Ready |
| MAIL-004 | Get sent emails | List of sent emails | 🔵 Ready |
| MAIL-005 | Get spam emails | List of spam emails | 🔵 Ready |
| MAIL-006 | Get email by ID | Email details | 🔵 Ready |
| MAIL-007 | Get email by invalid ID | 404 Not Found | 🔵 Ready |
| MAIL-008 | Mark email as read | isRead = true | 🔵 Ready |
| MAIL-009 | Delete email | Email marked as deleted | 🔵 Ready |

### 1.3 Spam Detection Tests

| Test ID | Test Case | Expected Result | Status |
|---------|-----------|-----------------|--------|
| SPAM-001 | Check normal email | is_spam: false, low score | 🔵 Ready |
| SPAM-002 | Check spam email with keywords | is_spam: true, high score | 🔵 Ready |
| SPAM-003 | Check email with "FREE" keyword | Higher spam score | 🔵 Ready |
| SPAM-004 | Check email with multiple spam indicators | is_spam: true | 🔵 Ready |
| SPAM-005 | AI service health check | status: healthy | 🔵 Ready |

### 1.4 Crypto Service Tests

| Test ID | Test Case | Expected Result | Status |
|---------|-----------|-----------------|--------|
| CRYPTO-001 | Encrypt plain text | Encrypted string returned | 🔵 Ready |
| CRYPTO-002 | Decrypt encrypted text | Original text returned | 🔵 Ready |
| CRYPTO-003 | Encrypt/Decrypt round trip | Text matches original | 🔵 Ready |
| CRYPTO-004 | Decrypt with wrong key | Error or corrupted data | 🔵 Ready |

---

## 2. API Testing Guide

### 2.1 Using cURL

#### Register User
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"password123","fullName":"Test User"}'
```

#### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"password123"}'
```

#### Send Email (with JWT)
```bash
curl -X POST http://localhost:8080/api/mails/send \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{"receiverEmail":"recipient@example.com","subject":"Hello","body":"This is a test email"}'
```

#### Get Inbox
```bash
curl -X GET http://localhost:8080/api/mails/inbox \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

#### Check Spam (AI Service)
```bash
curl -X POST http://localhost:8000/check-spam \
  -H "Content-Type: application/json" \
  -d '{"subject":"FREE MONEY NOW!!!","body":"Click here to claim your FREE prize!"}'
```

### 2.2 Using Postman

Import the following collection:

```json
{
  "info": {
    "name": "Email System API",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "item": [
    {
      "name": "Auth",
      "item": [
        {
          "name": "Register",
          "request": {
            "method": "POST",
            "url": "{{baseUrl}}/api/auth/register",
            "body": {
              "mode": "raw",
              "raw": "{\"email\":\"test@example.com\",\"password\":\"password123\",\"fullName\":\"Test User\"}",
              "options": {"raw": {"language": "json"}}
            }
          }
        },
        {
          "name": "Login",
          "request": {
            "method": "POST",
            "url": "{{baseUrl}}/api/auth/login",
            "body": {
              "mode": "raw",
              "raw": "{\"email\":\"test@example.com\",\"password\":\"password123\"}",
              "options": {"raw": {"language": "json"}}
            }
          }
        }
      ]
    },
    {
      "name": "Mail",
      "item": [
        {
          "name": "Send Email",
          "request": {
            "method": "POST",
            "url": "{{baseUrl}}/api/mails/send",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}],
            "body": {
              "mode": "raw",
              "raw": "{\"receiverEmail\":\"recipient@example.com\",\"subject\":\"Hello\",\"body\":\"Test message\"}",
              "options": {"raw": {"language": "json"}}
            }
          }
        },
        {
          "name": "Get Inbox",
          "request": {
            "method": "GET",
            "url": "{{baseUrl}}/api/mails/inbox",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}]
          }
        }
      ]
    }
  ],
  "variable": [
    {"key": "baseUrl", "value": "http://localhost:8080"},
    {"key": "token", "value": ""}
  ]
}
```

---

## 3. Test Data

### 3.1 Sample Users (Pre-loaded in Development)

| Email | Password | Full Name |
|-------|----------|-----------|
| alice@email.com | password123 | Alice Johnson |
| bob@email.com | password123 | Bob Smith |
| charlie@email.com | password123 | Charlie Brown |

### 3.2 Spam Test Examples

**Spam Email (should be detected):**
```
Subject: "🎉 CONGRATULATIONS! You WON $1,000,000!!!"
Body: "Dear Winner, You have been selected to receive FREE money! 
       Click here NOW to claim your prize. Act FAST! Limited time offer.
       Call us at 1-800-WIN-CASH. This is 100% GUARANTEED!"
```

**Normal Email (should NOT be spam):**
```
Subject: "Meeting Tomorrow at 3 PM"
Body: "Hi team, Just a reminder about our scheduled meeting tomorrow 
       at 3 PM in the conference room. Please bring your reports.
       Best regards, John"
```

---

## 4. Performance Benchmarks

### 4.1 Expected Response Times

| Endpoint | Target | Acceptable |
|----------|--------|------------|
| POST /auth/login | < 200ms | < 500ms |
| POST /auth/register | < 300ms | < 800ms |
| GET /mails/inbox | < 100ms | < 300ms |
| POST /mails/send | < 500ms | < 1000ms |
| POST /check-spam (AI) | < 200ms | < 500ms |

### 4.2 Load Testing Recommendations

```bash
# Using Apache Benchmark
ab -n 1000 -c 10 -H "Authorization: Bearer TOKEN" http://localhost:8080/api/mails/inbox

# Using k6
k6 run --vus 10 --duration 30s loadtest.js
```

---

## 5. Test Environment Setup

### 5.1 Development Mode

```bash
# Backend (H2 Database)
cd emailsytem
./mvnw spring-boot:run

# AI Service
cd ai-service
pip install -r requirements.txt
python main.py

# Frontend
cd frontend
npm install
npm run dev
```

### 5.2 Docker Mode

```bash
docker-compose up -d
```

### 5.3 Verify Services

```bash
# Backend health
curl http://localhost:8080/api/auth/me

# AI service health
curl http://localhost:8000/health

# Frontend
open http://localhost:5173
```

---

## 6. Known Issues & Limitations

1. **H2 Console Access**: Only available in development profile
2. **JWT Expiration**: Tokens expire after 24 hours
3. **Spam Detection**: Model accuracy depends on training data
4. **Email Encryption**: Optional, can be disabled per email
5. **File Attachments**: Not implemented in v1.0

---

## 7. Checklist trước khi chạy

### Backend
- [ ] Java 17+ installed
- [ ] Maven 3.6+ installed
- [ ] `application.properties` configured

### AI Service
- [ ] Python 3.9+ installed
- [ ] Required packages installed
- [ ] Model trained on first startup

### Frontend
- [ ] Node.js 18+ installed
- [ ] npm packages installed
- [ ] API URL configured

### Docker (Optional)
- [ ] Docker Desktop running
- [ ] Docker Compose installed
- [ ] Ports 5173, 8080, 8000, 3306 available

---

*Test Report - Email System v1.0.0*
*Generated: 2024*
