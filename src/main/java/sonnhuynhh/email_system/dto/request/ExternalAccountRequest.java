package sonnhuynhh.email_system.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExternalAccountRequest {
    
    @NotBlank(message = "External email is required")
    @Email(message = "Invalid email format")
    private String externalEmail;
    
    @NotBlank(message = "Password/App Password is required")
    private String password;
    
    @NotBlank(message = "Provider is required")
    private String provider; // GMAIL, YAHOO, OUTLOOK, CUSTOM
    
    // Optional for CUSTOM provider
    private String smtpHost;
    private Integer smtpPort;
    private String imapHost;
    private Integer imapPort;
}
