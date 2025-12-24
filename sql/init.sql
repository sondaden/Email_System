-- =====================================================
-- EMAIL SYSTEM DATABASE INITIALIZATION SCRIPT
-- =====================================================

-- Tạo Database (nếu chưa có)
CREATE DATABASE IF NOT EXISTS emaildb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE emaildb;

-- =====================================================
-- BẢNG USERS (Người dùng)
-- =====================================================
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255),
    public_key TEXT,
    private_key_encrypted TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_users_email (email),
    INDEX idx_users_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- BẢNG MAILS (Email)
-- =====================================================
CREATE TABLE IF NOT EXISTS mails (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    is_encrypted BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (receiver_id) REFERENCES users(id) ON DELETE CASCADE,
    
    INDEX idx_mails_sender (sender_id),
    INDEX idx_mails_receiver (receiver_id),
    INDEX idx_mails_spam (is_spam),
    INDEX idx_mails_read (is_read),
    INDEX idx_mails_created (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- DỮ LIỆU MẪU (Sample Data)
-- =====================================================

-- Thêm users mẫu (password: password123 được hash bằng BCrypt)
-- BCrypt hash của "password123"
INSERT INTO users (email, password_hash, full_name, is_active) VALUES
    ('alice@email.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Alice Johnson', TRUE),
    ('bob@email.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Bob Smith', TRUE),
    ('charlie@email.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Charlie Brown', TRUE)
ON DUPLICATE KEY UPDATE full_name = VALUES(full_name);

-- Thêm emails mẫu
INSERT INTO mails (sender_id, receiver_id, subject, body_plain, spam_score, is_spam, is_read) VALUES
    -- Alice gửi cho Bob
    (1, 2, 'Chào Bob!', 'Xin chào Bob, rất vui được làm quen với bạn. Chúng ta có thể họp vào tuần sau không?', 0.1, FALSE, FALSE),
    
    -- Bob gửi cho Alice
    (2, 1, 'Re: Chào Bob!', 'Chào Alice, tôi cũng rất vui! Tuần sau tôi rảnh vào thứ 3 và thứ 5.', 0.05, FALSE, TRUE),
    
    -- Charlie gửi cho Alice
    (3, 1, 'Dự án mới', 'Hi Alice, tôi muốn thảo luận về dự án mới. Bạn có thời gian không?', 0.08, FALSE, FALSE),
    
    -- Spam email cho Bob
    (1, 2, '🎉 CHÚC MỪNG BẠN TRÚNG THƯỞNG!!!', 'Bạn đã trúng 1 TRIỆU DOLLAR! Click ngay để nhận thưởng MIỄN PHÍ! Ưu đãi có hạn!', 0.95, TRUE, FALSE),
    
    -- Alice gửi cho Charlie
    (1, 3, 'Meeting notes', 'Đây là ghi chú cuộc họp hôm nay. Vui lòng review và cho ý kiến.', 0.02, FALSE, FALSE);

-- =====================================================
-- VIEWS (Để truy vấn dễ hơn)
-- =====================================================

-- View: Inbox của user
CREATE OR REPLACE VIEW v_inbox AS
SELECT 
    m.id,
    m.subject,
    m.body_plain,
    m.spam_score,
    m.is_spam,
    m.is_read,
    m.created_at,
    s.email AS sender_email,
    s.full_name AS sender_name,
    r.email AS receiver_email,
    r.full_name AS receiver_name
FROM mails m
JOIN users s ON m.sender_id = s.id
JOIN users r ON m.receiver_id = r.id
WHERE m.is_deleted = FALSE
ORDER BY m.created_at DESC;

-- View: Thống kê email
CREATE OR REPLACE VIEW v_mail_stats AS
SELECT 
    u.id AS user_id,
    u.email,
    u.full_name,
    (SELECT COUNT(*) FROM mails WHERE receiver_id = u.id AND is_deleted = FALSE) AS inbox_count,
    (SELECT COUNT(*) FROM mails WHERE receiver_id = u.id AND is_read = FALSE AND is_deleted = FALSE) AS unread_count,
    (SELECT COUNT(*) FROM mails WHERE sender_id = u.id) AS sent_count,
    (SELECT COUNT(*) FROM mails WHERE receiver_id = u.id AND is_spam = TRUE AND is_deleted = FALSE) AS spam_count
FROM users u;

-- =====================================================
-- STORED PROCEDURES
-- =====================================================

-- Procedure: Lấy inbox của user
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS sp_get_inbox(IN p_user_id BIGINT)
BEGIN
    SELECT 
        m.id,
        m.subject,
        LEFT(m.body_plain, 100) AS preview,
        m.is_read,
        m.is_spam,
        m.spam_score,
        m.created_at,
        s.email AS sender_email,
        s.full_name AS sender_name
    FROM mails m
    JOIN users s ON m.sender_id = s.id
    WHERE m.receiver_id = p_user_id 
      AND m.is_deleted = FALSE 
      AND m.is_spam = FALSE
    ORDER BY m.created_at DESC;
END //
DELIMITER ;

-- Procedure: Đánh dấu đã đọc
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS sp_mark_as_read(IN p_mail_id BIGINT)
BEGIN
    UPDATE mails SET is_read = TRUE WHERE id = p_mail_id;
END //
DELIMITER ;

-- =====================================================
-- QUERIES HỮU ÍCH
-- =====================================================

-- Query 1: Xem tất cả users
-- SELECT * FROM users;

-- Query 2: Xem inbox của user có id = 1
-- CALL sp_get_inbox(1);

-- Query 3: Xem thống kê
-- SELECT * FROM v_mail_stats;

-- Query 4: Xem emails chưa đọc
-- SELECT * FROM v_inbox WHERE is_read = FALSE;

-- Query 5: Xem spam emails
-- SELECT * FROM v_inbox WHERE is_spam = TRUE;

-- Query 6: Đếm emails theo user
-- SELECT 
--     u.email,
--     COUNT(DISTINCT CASE WHEN m.sender_id = u.id THEN m.id END) AS sent,
--     COUNT(DISTINCT CASE WHEN m.receiver_id = u.id THEN m.id END) AS received
-- FROM users u
-- LEFT JOIN mails m ON u.id = m.sender_id OR u.id = m.receiver_id
-- GROUP BY u.id, u.email;
