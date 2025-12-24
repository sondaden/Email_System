package sonnhuynhh.email_system.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendMailRequest {
    
    @NotBlank(message = "Recipient email is required")
    @Email(message = "Invalid recipient email format")
    private String to;
    
    @NotBlank(message = "Subject is required")
    private String subject;
    
    @NotBlank(message = "Body is required")
    private String body;
    
    @Builder.Default
    private Boolean encrypt = false;
    
    // ID của mail đang reply (nếu là reply)
    private Long replyToId;
}
