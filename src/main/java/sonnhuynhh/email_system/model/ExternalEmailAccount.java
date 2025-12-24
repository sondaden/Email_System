package sonnhuynhh.email_system.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "external_email_accounts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExternalEmailAccount {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @Column(nullable = false)
    private String externalEmail; // e.g. user@gmail.com
    
    @Column(length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private EmailProvider provider = EmailProvider.GMAIL;
    
    // SMTP Configuration (Sending)
    @Column(length = 100)
    private String smtpHost;
    
    private Integer smtpPort;
    
    // IMAP Configuration (Receiving)
    @Column(length = 100)
    private String imapHost;
    
    private Integer imapPort;
    
    // Credentials (encrypted)
    @Column(columnDefinition = "TEXT")
    private String passwordEncrypted;
    
    @Builder.Default
    private Boolean isActive = true;
    
    @Builder.Default
    private Boolean useSsl = true;
    
    @Builder.Default
    private Boolean useStartTls = true;
    
    private LocalDateTime lastSyncAt;
    
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime updatedAt;
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    // Email provider enum
    public enum EmailProvider {
        GMAIL("smtp.gmail.com", 587, "imap.gmail.com", 993),
        YAHOO("smtp.mail.yahoo.com", 587, "imap.mail.yahoo.com", 993),
        OUTLOOK("smtp.office365.com", 587, "outlook.office365.com", 993),
        CUSTOM(null, null, null, null);
        
        private final String defaultSmtpHost;
        private final Integer defaultSmtpPort;
        private final String defaultImapHost;
        private final Integer defaultImapPort;
        
        EmailProvider(String smtpHost, Integer smtpPort, String imapHost, Integer imapPort) {
            this.defaultSmtpHost = smtpHost;
            this.defaultSmtpPort = smtpPort;
            this.defaultImapHost = imapHost;
            this.defaultImapPort = imapPort;
        }
        
        public String getDefaultSmtpHost() { return defaultSmtpHost; }
        public Integer getDefaultSmtpPort() { return defaultSmtpPort; }
        public String getDefaultImapHost() { return defaultImapHost; }
        public Integer getDefaultImapPort() { return defaultImapPort; }
    }
}
