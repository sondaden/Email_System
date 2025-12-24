package sonnhuynhh.email_system.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mails")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Mail {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_id", nullable = false)
    private User receiver;
    
    @Column(length = 500)
    private String subject;
    
    @Column(columnDefinition = "TEXT")
    private String bodyEncrypted;
    
    @Column(columnDefinition = "TEXT")
    private String bodyPlain;
    
    @Column(columnDefinition = "LONGTEXT")
    private String bodyHtml;
    
    @Column(columnDefinition = "TEXT")
    private String signature;
    
    // Thread support - ID của thread gốc (mail đầu tiên trong chuỗi)
    private Long threadId;
    
    // Parent mail - mail mà email này reply lại
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Mail parent;
    
    @Builder.Default
    private Double spamScore = 0.0;
    
    @Builder.Default
    private Boolean isSpam = false;
    
    @Builder.Default
    private Boolean isRead = false;
    
    @Builder.Default
    private Boolean deletedBySender = false;
    
    @Builder.Default
    private Boolean deletedByReceiver = false;
    
    @Builder.Default
    private Boolean isEncrypted = false;
    
    // External email fields
    @Builder.Default
    private Boolean isExternal = false;
    
    @Column(length = 255)
    private String externalFrom; // Original sender email for external emails
    
    @Column(length = 255)
    private String externalSenderName; // Original sender name for external emails
    
    @Column(length = 255)
    private String externalAccountEmail; // Which external account synced this
    
    @Column(length = 255)
    private String externalMessageId; // IMAP Message-ID to prevent duplicates
    
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
    
    /**
     * Lấy preview của nội dung mail (100 ký tự đầu)
     */
    public String getPreview() {
        String content = bodyPlain != null ? bodyPlain : "";
        if (content.length() > 100) {
            return content.substring(0, 100) + "...";
        }
        return content;
    }
}
