package sonnhuynhh.email_system.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EncryptRequest {
    
    @NotBlank(message = "Content is required")
    private String content;
    
    private String recipientEmail;
}
