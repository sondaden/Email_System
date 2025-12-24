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
public class DecryptRequest {
    
    @NotBlank(message = "Encrypted content is required")
    private String encrypted;
}
