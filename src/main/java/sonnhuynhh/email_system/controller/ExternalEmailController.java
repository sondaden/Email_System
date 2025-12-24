package sonnhuynhh.email_system.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import sonnhuynhh.email_system.dto.request.ExternalAccountRequest;
import sonnhuynhh.email_system.dto.request.SendExternalEmailRequest;
import sonnhuynhh.email_system.dto.response.ApiResponse;
import sonnhuynhh.email_system.dto.response.ExternalAccountResponse;
import sonnhuynhh.email_system.service.ExternalEmailService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/external-email")
@RequiredArgsConstructor
public class ExternalEmailController {
    
    private final ExternalEmailService externalEmailService;
    
    /**
     * Get all external email accounts for current user
     */
    @GetMapping("/accounts")
    public ResponseEntity<ApiResponse<List<ExternalAccountResponse>>> getAccounts(
            @AuthenticationPrincipal UserDetails userDetails) {
        List<ExternalAccountResponse> accounts = externalEmailService.getExternalAccounts(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("External accounts retrieved", accounts));
    }
    
    /**
     * Add new external email account
     */
    @PostMapping("/accounts")
    public ResponseEntity<ApiResponse<ExternalAccountResponse>> addAccount(
            @Valid @RequestBody ExternalAccountRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        ExternalAccountResponse account = externalEmailService.addExternalAccount(request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("External account added successfully", account));
    }
    
    /**
     * Delete external email account
     */
    @DeleteMapping("/accounts/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        externalEmailService.deleteExternalAccount(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("External account deleted", null));
    }
    
    /**
     * Test connection to external email server
     */
    @PostMapping("/accounts/{id}/test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> testConnection(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        boolean success = externalEmailService.testConnection(id, userDetails.getUsername());
        Map<String, Object> result = Map.of(
            "success", success,
            "message", success ? "Connection successful!" : "Connection failed. Check your credentials."
        );
        return ResponseEntity.ok(ApiResponse.success("Connection test completed", result));
    }
    
    /**
     * Send email via external SMTP
     */
    @PostMapping("/send")
    public ResponseEntity<ApiResponse<Void>> sendExternalEmail(
            @Valid @RequestBody SendExternalEmailRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        externalEmailService.sendExternalEmail(request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Email sent successfully via external account", null));
    }
    
    /**
     * Fetch emails from external IMAP server
     */
    @PostMapping("/accounts/{id}/sync")
    public ResponseEntity<ApiResponse<Map<String, Object>>> syncEmails(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        int count = externalEmailService.fetchExternalEmails(id, userDetails.getUsername());
        Map<String, Object> result = Map.of(
            "importedCount", count,
            "message", "Imported " + count + " emails from external account"
        );
        return ResponseEntity.ok(ApiResponse.success("Sync completed", result));
    }
    
    /**
     * Get available email providers
     */
    @GetMapping("/providers")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getProviders() {
        List<Map<String, Object>> providers = List.of(
            Map.of("name", "GMAIL", "label", "Gmail", "smtpHost", "smtp.gmail.com", "smtpPort", 587, "imapHost", "imap.gmail.com", "imapPort", 993),
            Map.of("name", "YAHOO", "label", "Yahoo Mail", "smtpHost", "smtp.mail.yahoo.com", "smtpPort", 587, "imapHost", "imap.mail.yahoo.com", "imapPort", 993),
            Map.of("name", "OUTLOOK", "label", "Outlook/Hotmail", "smtpHost", "smtp.office365.com", "smtpPort", 587, "imapHost", "outlook.office365.com", "imapPort", 993),
            Map.of("name", "CUSTOM", "label", "Custom SMTP/IMAP", "smtpHost", "", "smtpPort", 587, "imapHost", "", "imapPort", 993)
        );
        return ResponseEntity.ok(ApiResponse.success("Providers list", providers));
    }
}
