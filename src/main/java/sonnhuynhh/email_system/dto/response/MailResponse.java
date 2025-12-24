package sonnhuynhh.email_system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MailResponse {
    private Long id;
    private UserResponse sender;
    private UserResponse receiver;
    private String subject;
    private String preview;
    private Boolean isSpam;
    private Double spamScore;
    private Boolean isRead;
    private Boolean isEncrypted;
    private String externalSenderName;
    private LocalDateTime createdAt;
}
