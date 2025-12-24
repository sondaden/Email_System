package sonnhuynhh.email_system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MailDetailResponse {
    private Long id;
    private UserResponse sender;
    private UserResponse receiver;
    private String subject;
    private String body;
    private String bodyHtml;
    private String externalSenderName;
    private String externalAccountEmail;
    private Boolean isSpam;
    private Double spamScore;
    private Boolean isRead;
    private Boolean isEncrypted;
    private String signature;
    private Boolean signatureValid;
    private LocalDateTime createdAt;
    
    // Sentiment analysis
    private String sentiment;      // POSITIVE, NEGATIVE, NEUTRAL
    private Double sentimentScore; // -1.0 to 1.0
    private String sentimentEmoji; // 😊, 😞, 😐
    
    // Thread support
    private Long threadId;
    private Long parentId;
    private List<MailDetailResponse> threadMails; // Tất cả mail trong thread
}
