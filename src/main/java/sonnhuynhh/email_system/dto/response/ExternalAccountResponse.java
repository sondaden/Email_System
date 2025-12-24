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
public class ExternalAccountResponse {
    private Long id;
    private String externalEmail;
    private String provider;
    private String smtpHost;
    private Integer smtpPort;
    private String imapHost;
    private Integer imapPort;
    private Boolean isActive;
    private LocalDateTime lastSyncAt;
    private LocalDateTime createdAt;
}
