package sonnhuynhh.email_system.service;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sonnhuynhh.email_system.dto.request.ExternalAccountRequest;
import sonnhuynhh.email_system.dto.request.SendExternalEmailRequest;
import sonnhuynhh.email_system.dto.response.ExternalAccountResponse;
import sonnhuynhh.email_system.dto.response.SpamCheckResponse;
import sonnhuynhh.email_system.exception.UserNotFoundException;
import sonnhuynhh.email_system.model.ExternalEmailAccount;
import sonnhuynhh.email_system.model.ExternalEmailAccount.EmailProvider;
import sonnhuynhh.email_system.model.Mail;
import sonnhuynhh.email_system.model.User;
import sonnhuynhh.email_system.repository.ExternalEmailAccountRepository;
import sonnhuynhh.email_system.repository.MailRepository;
import sonnhuynhh.email_system.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExternalEmailService {
    
    private final ExternalEmailAccountRepository externalAccountRepository;
    private final UserRepository userRepository;
    private final MailRepository mailRepository;
    private final CryptoService cryptoService;
    private final SpamDetectionService spamDetectionService;
    
    /**
     * Add external email account for a user
     */
    @Transactional
    public ExternalAccountResponse addExternalAccount(ExternalAccountRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        // Check if account already exists
        if (externalAccountRepository.existsByUserAndExternalEmail(user, request.getExternalEmail())) {
            throw new RuntimeException("External account already linked: " + request.getExternalEmail());
        }
        
        EmailProvider provider = EmailProvider.valueOf(request.getProvider().toUpperCase());
        
        // Encrypt the password
        String encryptedPassword = cryptoService.encrypt(request.getPassword());
        
        ExternalEmailAccount account = ExternalEmailAccount.builder()
            .user(user)
            .externalEmail(request.getExternalEmail())
            .provider(provider)
            .smtpHost(provider == EmailProvider.CUSTOM ? request.getSmtpHost() : provider.getDefaultSmtpHost())
            .smtpPort(provider == EmailProvider.CUSTOM ? request.getSmtpPort() : provider.getDefaultSmtpPort())
            .imapHost(provider == EmailProvider.CUSTOM ? request.getImapHost() : provider.getDefaultImapHost())
            .imapPort(provider == EmailProvider.CUSTOM ? request.getImapPort() : provider.getDefaultImapPort())
            .passwordEncrypted(encryptedPassword)
            .isActive(true)
            .build();
        
        account = externalAccountRepository.save(account);
        log.info("External account added: {} for user {}", request.getExternalEmail(), userEmail);
        
        return mapToResponse(account);
    }
    
    /**
     * Get all external accounts for a user
     */
    public List<ExternalAccountResponse> getExternalAccounts(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        return externalAccountRepository.findByUser(user).stream()
            .map(this::mapToResponse)
            .toList();
    }
    
    /**
     * Delete external account
     */
    @Transactional
    public void deleteExternalAccount(Long accountId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        ExternalEmailAccount account = externalAccountRepository.findById(accountId)
            .orElseThrow(() -> new RuntimeException("Account not found"));
        
        if (!account.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Account not found");
        }
        
        externalAccountRepository.delete(account);
        log.info("External account deleted: {}", account.getExternalEmail());
    }
    
    /**
     * Test connection to external email server
     */
    public boolean testConnection(Long accountId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        ExternalEmailAccount account = externalAccountRepository.findById(accountId)
            .orElseThrow(() -> new RuntimeException("Account not found"));
        
        if (!account.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Account not found");
        }
        
        try {
            // Test SMTP connection
            String password = cryptoService.decrypt(account.getPasswordEncrypted());
            Session session = createSmtpSession(account, password);
            Transport transport = session.getTransport("smtp");
            transport.connect();
            transport.close();
            
            log.info("SMTP connection test successful for {}", account.getExternalEmail());
            return true;
        } catch (Exception e) {
            log.error("Connection test failed for {}: {}", account.getExternalEmail(), e.getMessage());
            return false;
        }
    }
    
    /**
     * Send email via external SMTP
     */
    @Transactional
    public void sendExternalEmail(SendExternalEmailRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        // Get external account
        List<ExternalEmailAccount> accounts = externalAccountRepository.findByUserAndIsActiveTrue(user);
        if (accounts.isEmpty()) {
            throw new RuntimeException("No active external email account found. Please add one first.");
        }
        
        ExternalEmailAccount account;
        if (request.getExternalAccountId() != null) {
            account = externalAccountRepository.findById(request.getExternalAccountId())
                .orElseThrow(() -> new RuntimeException("External account not found"));
        } else {
            account = accounts.get(0); // Use first active account
        }
        
        try {
            String password = cryptoService.decrypt(account.getPasswordEncrypted());
            Session session = createSmtpSession(account, password);
            
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(account.getExternalEmail()));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(request.getTo()));
            message.setSubject(request.getSubject());
            message.setText(request.getBody());
            message.setSentDate(new Date());
            
            Transport.send(message);
            
            log.info("External email sent from {} to {}", account.getExternalEmail(), request.getTo());
            
        } catch (Exception e) {
            log.error("Failed to send external email: {}", e.getMessage());
            throw new RuntimeException("Failed to send email: " + e.getMessage());
        }
    }
    
    /**
     * Fetch emails via IMAP and import to inbox
     */
    @Transactional
    public int fetchExternalEmails(Long accountId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        ExternalEmailAccount account = externalAccountRepository.findById(accountId)
            .orElseThrow(() -> new RuntimeException("Account not found"));
        
        if (!account.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Account not found");
        }
        
        int importedCount = 0;
        Store store = null;
        Folder inbox = null;
        
        try {
            String password = cryptoService.decrypt(account.getPasswordEncrypted());
            Properties props = createImapProperties(account);
            
            Session session = Session.getInstance(props);
            store = session.getStore("imaps");
            store.connect(account.getImapHost(), account.getExternalEmail(), password);
            
            inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_ONLY);
            
            // Get last 20 messages (for simplicity)
            int messageCount = inbox.getMessageCount();
            int start = Math.max(1, messageCount - 19);
            Message[] messages = inbox.getMessages(start, messageCount);
            
            for (Message message : messages) {
                try {
                    // Extract Message-ID for duplicate checking
                    String[] messageIdHeader = message.getHeader("Message-ID");
                    String externalMessageId = (messageIdHeader != null && messageIdHeader.length > 0) 
                        ? messageIdHeader[0] 
                        : (message.getSubject() + "_" + message.getSentDate().getTime());
                    
                    // Check if already imported (and not deleted)
                    if (mailRepository.existsByExternalMessageIdAndNotDeleted(externalMessageId, user)) {
                        continue;
                    }
                    
                    SenderInfo senderInfo = extractSenderInfo(message.getFrom());
                    String fromEmail = senderInfo.getEmail();
                    String senderName = senderInfo.getName();
                    
                    String subject = message.getSubject() != null ? message.getSubject() : "(No Subject)";
                    
                    Map<String, String> bodyMap = extractEmailBody(message);
                    String bodyPlain = bodyMap.get("text");
                    String bodyHtml = bodyMap.get("html");
                    
                    // Create spam check (use plain text for spam check)
                    SpamCheckResponse spamCheck = spamDetectionService.checkSpam(subject, bodyPlain);
                    
                    // Create mail entry
                    Mail mail = Mail.builder()
                        .sender(user) 
                        .receiver(user)
                        .subject("[External] " + subject)
                        .bodyPlain(bodyPlain)
                        .bodyHtml(bodyHtml)
                        .isSpam(spamCheck.getIsSpam())
                        .spamScore(spamCheck.getSpamScore())
                        .isRead(false)
                        .isEncrypted(false)
                        .externalFrom(fromEmail)
                        .externalSenderName(senderName)
                        .externalAccountEmail(account.getExternalEmail())
                        .externalMessageId(externalMessageId)
                        .isExternal(true)
                        .build();
                    
                    mailRepository.save(mail);
                    importedCount++;
                    
                } catch (Exception e) {
                    log.warn("Failed to import message: {}", e.getMessage());
                }
            }
            
            // Update last sync time
            account.setLastSyncAt(LocalDateTime.now());
            externalAccountRepository.save(account);
            
            log.info("Imported {} emails from {}", importedCount, account.getExternalEmail());
            
        } catch (Exception e) {
            log.error("Failed to fetch external emails: {}", e.getMessage());
            throw new RuntimeException("Failed to fetch emails: " + e.getMessage());
        } finally {
            try {
                if (inbox != null && inbox.isOpen()) inbox.close(false);
                if (store != null) store.close();
            } catch (Exception e) {
                log.warn("Error closing IMAP connection: {}", e.getMessage());
            }
        }
        
        return importedCount;
    }
    
    // Helper methods
    
    private Session createSmtpSession(ExternalEmailAccount account, String password) {
        Properties props = new Properties();
        props.put("mail.smtp.host", account.getSmtpHost());
        props.put("mail.smtp.port", String.valueOf(account.getSmtpPort()));
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.ssl.trust", account.getSmtpHost());
        
        return Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(account.getExternalEmail(), password);
            }
        });
    }
    
    private Properties createImapProperties(ExternalEmailAccount account) {
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", account.getImapHost());
        props.put("mail.imaps.port", String.valueOf(account.getImapPort()));
        props.put("mail.imaps.ssl.enable", "true");
        props.put("mail.imaps.ssl.trust", account.getImapHost());
        return props;
    }
    
    private SenderInfo extractSenderInfo(Address[] addresses) {
        if (addresses == null || addresses.length == 0) {
            return new SenderInfo("Unknown", "unknown@external.com");
        }
        
        InternetAddress addr = (InternetAddress) addresses[0];
        String email = addr.getAddress();
        String name = addr.getPersonal();
        
        if (name == null || name.isEmpty()) {
            name = email;
        }
        
        return new SenderInfo(name, email);
    }
    
    @Data
    @AllArgsConstructor
    private static class SenderInfo {
        private String name;
        private String email;
    }
    
    private Map<String, String> extractEmailBody(Message message) throws Exception {
        Map<String, String> bodyMap = new HashMap<>();
        bodyMap.put("text", "");
        bodyMap.put("html", null);
        
        Object content = message.getContent();
        if (content instanceof String) {
            if (message.isMimeType("text/html")) {
                bodyMap.put("html", (String) content);
            } else {
                bodyMap.put("text", (String) content);
            }
        } else if (content instanceof Multipart) {
            extractFromMultipart((Multipart) content, bodyMap);
        }
        
        return bodyMap;
    }
    
    private void extractFromMultipart(Multipart multipart, Map<String, String> bodyMap) throws Exception {
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            if (part.isMimeType("text/plain")) {
                String currentText = bodyMap.get("text");
                bodyMap.put("text", currentText + (String) part.getContent());
            } else if (part.isMimeType("text/html")) {
                String currentHtml = bodyMap.get("html");
                bodyMap.put("html", (currentHtml == null ? "" : currentHtml) + (String) part.getContent());
            } else if (part.getContent() instanceof Multipart) {
                extractFromMultipart((Multipart) part.getContent(), bodyMap);
            }
        }
    }
    
    private ExternalAccountResponse mapToResponse(ExternalEmailAccount account) {
        return ExternalAccountResponse.builder()
            .id(account.getId())
            .externalEmail(account.getExternalEmail())
            .provider(account.getProvider().name())
            .smtpHost(account.getSmtpHost())
            .smtpPort(account.getSmtpPort())
            .imapHost(account.getImapHost())
            .imapPort(account.getImapPort())
            .isActive(account.getIsActive())
            .lastSyncAt(account.getLastSyncAt())
            .createdAt(account.getCreatedAt())
            .build();
    }
}
