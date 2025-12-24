package sonnhuynhh.email_system.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import sonnhuynhh.email_system.model.Mail;
import sonnhuynhh.email_system.model.User;

import java.util.List;

@Repository
public interface MailRepository extends JpaRepository<Mail, Long> {
    
    // Inbox: mail nhận được, chưa xóa bởi receiver
    @Query("SELECT m FROM Mail m WHERE m.receiver = :user AND m.deletedByReceiver = false ORDER BY m.createdAt DESC")
    Page<Mail> findInboxByUser(@Param("user") User user, Pageable pageable);
    
    // Sent: mail đã gửi, chưa xóa bởi sender
    @Query("SELECT m FROM Mail m WHERE m.sender = :user AND m.deletedBySender = false ORDER BY m.createdAt DESC")
    Page<Mail> findSentByUser(@Param("user") User user, Pageable pageable);
    
    // Spam: mail spam trong inbox, chưa xóa bởi receiver
    @Query("SELECT m FROM Mail m WHERE m.receiver = :user AND m.isSpam = true AND m.deletedByReceiver = false ORDER BY m.createdAt DESC")
    Page<Mail> findSpamByUser(@Param("user") User user, Pageable pageable);
    
    // Đếm mail chưa đọc (chưa xóa bởi receiver)
    @Query("SELECT COUNT(m) FROM Mail m WHERE m.receiver = :user AND m.isRead = false AND m.deletedByReceiver = false")
    long countUnreadByUser(@Param("user") User user);
    
    // Tìm mail giữa 2 người
    @Query("SELECT m FROM Mail m WHERE (m.sender = :user1 AND m.receiver = :user2) OR (m.sender = :user2 AND m.receiver = :user1) ORDER BY m.createdAt DESC")
    List<Mail> findConversation(@Param("user1") User user1, @Param("user2") User user2);
    
    // Lấy tất cả mail trong một thread
    @Query("SELECT m FROM Mail m WHERE m.threadId = :threadId ORDER BY m.createdAt ASC")
    List<Mail> findByThreadId(@Param("threadId") Long threadId);
    
    // Lấy các mail reply của một mail
    @Query("SELECT m FROM Mail m WHERE m.parent.id = :parentId ORDER BY m.createdAt ASC")
    List<Mail> findReplies(@Param("parentId") Long parentId);
    
    // Kiểm tra tồn tại mail ngoại (Message-ID), chỉ tính nếu chưa bị xóa bởi receiver và đúng user
    @Query("SELECT COUNT(m) > 0 FROM Mail m WHERE m.externalMessageId = :messageId AND m.receiver = :user AND m.deletedByReceiver = false")
    boolean existsByExternalMessageIdAndNotDeleted(@Param("messageId") String messageId, @Param("user") User user);
    
    // Xóa tất cả spam của user (Hard delete để có thể sync lại)
    @Modifying
    @Query("DELETE FROM Mail m WHERE m.receiver = :user AND m.isSpam = true")
    void deleteAllSpamByUser(@Param("user") User user);
    
    // Xóa tất cả mail external của user (Hard delete để có thể sync lại)
    @Modifying
    @Query("DELETE FROM Mail m WHERE m.receiver = :user AND m.isExternal = true")
    void deleteAllExternalByReceiver(@Param("user") User user);
}
