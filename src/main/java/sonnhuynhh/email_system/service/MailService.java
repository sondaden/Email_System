package sonnhuynhh.email_system.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sonnhuynhh.email_system.dto.request.SendMailRequest;
import sonnhuynhh.email_system.dto.response.*;
import sonnhuynhh.email_system.exception.MailNotFoundException;
import sonnhuynhh.email_system.exception.UserNotFoundException;
import sonnhuynhh.email_system.model.Mail;
import sonnhuynhh.email_system.model.User;
import sonnhuynhh.email_system.repository.MailRepository;
import sonnhuynhh.email_system.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MailService {
    
    private final MailRepository mailRepository;
    private final UserRepository userRepository;
    private final CryptoService cryptoService;
    private final SpamDetectionService spamDetectionService;
    
    /**
     * Gửi mail mới
     */
    @Transactional
    public MailResponse sendMail(SendMailRequest request, String senderEmail) {
        // Lấy sender
        User sender = userRepository.findByEmail(senderEmail)
            .orElseThrow(() -> new UserNotFoundException("Sender not found"));
        
        // Lấy receiver
        User receiver = userRepository.findByEmail(request.getTo())
            .orElseThrow(() -> new UserNotFoundException("Recipient not found: " + request.getTo()));
        
        // Kiểm tra spam
        SpamCheckResponse spamCheck = spamDetectionService.checkSpam(request.getSubject(), request.getBody());
        
        // Mã hóa nội dung nếu được yêu cầu
        String bodyToStore = request.getBody();
        String encryptedBody = null;
        boolean isEncrypted = false;
        
        if (Boolean.TRUE.equals(request.getEncrypt())) {
            encryptedBody = cryptoService.encrypt(request.getBody());
            isEncrypted = true;
        }
        
        // Ký số nội dung
        String signature = cryptoService.signWithUserKey(request.getBody(), sender);
        
        // Xử lý thread nếu là reply
        Long threadId = null;
        Mail parentMail = null;
        
        if (request.getReplyToId() != null) {
            parentMail = mailRepository.findById(request.getReplyToId())
                .orElse(null);
            if (parentMail != null) {
                // Nếu parent có threadId, dùng threadId đó; nếu không, dùng id của parent
                threadId = parentMail.getThreadId() != null ? parentMail.getThreadId() : parentMail.getId();
            }
        }
        
        // Tạo mail
        Mail mail = Mail.builder()
            .sender(sender)
            .receiver(receiver)
            .subject(request.getSubject())
            .bodyPlain(bodyToStore)
            .bodyEncrypted(encryptedBody)
            .isEncrypted(isEncrypted)
            .signature(signature)
            .spamScore(spamCheck.getSpamScore())
            .isSpam(spamCheck.getIsSpam())
            .isRead(false)
            .deletedBySender(false)
            .deletedByReceiver(false)
            .threadId(threadId)
            .parent(parentMail)
            .build();
        
        mail = mailRepository.save(mail);
        
        // Nếu là mail gốc (không phải reply), set threadId = id của chính nó
        if (threadId == null) {
            mail.setThreadId(mail.getId());
            mail = mailRepository.save(mail);
        }
        
        return mapToMailResponse(mail);
    }
    
    /**
     * Lấy inbox
     */
    public Page<MailResponse> getInbox(String email, int page, int size) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        Pageable pageable = PageRequest.of(page, size);
        return mailRepository.findInboxByUser(user, pageable)
            .map(this::mapToMailResponse);
    }
    
    /**
     * Lấy mail đã gửi
     */
    public Page<MailResponse> getSentMails(String email, int page, int size) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        Pageable pageable = PageRequest.of(page, size);
        return mailRepository.findSentByUser(user, pageable)
            .map(this::mapToMailResponse);
    }
    
    /**
     * Lấy spam mails
     */
    public Page<MailResponse> getSpamMails(String email, int page, int size) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        Pageable pageable = PageRequest.of(page, size);
        return mailRepository.findSpamByUser(user, pageable)
            .map(this::mapToMailResponse);
    }
    
    /**
     * Lấy chi tiết mail
     */
    @Transactional
    public MailDetailResponse getMailDetail(Long mailId, String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        Mail mail = mailRepository.findById(mailId)
            .orElseThrow(() -> new MailNotFoundException("Mail not found"));
        
        // Kiểm tra quyền truy cập
        if (!mail.getSender().getId().equals(user.getId()) && 
            !mail.getReceiver().getId().equals(user.getId())) {
            throw new MailNotFoundException("Mail not found");
        }
        
        // Đánh dấu đã đọc nếu là người nhận
        if (mail.getReceiver().getId().equals(user.getId()) && !mail.getIsRead()) {
            mail.setIsRead(true);
            mailRepository.save(mail);
        }
        
        // Lấy tất cả mail trong thread
        List<MailDetailResponse> threadMails = null;
        if (mail.getThreadId() != null) {
            List<Mail> allThreadMails = mailRepository.findByThreadId(mail.getThreadId());
            threadMails = allThreadMails.stream()
                .filter(m -> {
                    // Lọc những mail mà user có quyền xem
                    boolean canView = m.getSender().getId().equals(user.getId()) || 
                                     m.getReceiver().getId().equals(user.getId());
                    // Và chưa bị xóa đối với user
                    boolean notDeleted = true;
                    if (m.getSender().getId().equals(user.getId())) {
                        notDeleted = !Boolean.TRUE.equals(m.getDeletedBySender());
                    }
                    if (m.getReceiver().getId().equals(user.getId())) {
                        notDeleted = notDeleted && !Boolean.TRUE.equals(m.getDeletedByReceiver());
                    }
                    return canView && notDeleted;
                })
                .map(m -> mapToMailDetailResponse(m, user))
                .collect(Collectors.toList());
        }
        
        MailDetailResponse response = mapToMailDetailResponse(mail, user);
        response.setThreadMails(threadMails);
        
        return response;
    }
    
    /**
     * Map Mail to MailDetailResponse
     */
    private MailDetailResponse mapToMailDetailResponse(Mail mail, User user) {
        // Giải mã nếu cần
        String body = mail.getBodyPlain();
        if (Boolean.TRUE.equals(mail.getIsEncrypted()) && mail.getBodyEncrypted() != null) {
            try {
                body = cryptoService.decrypt(mail.getBodyEncrypted());
            } catch (Exception e) {
                body = "[Encrypted content - unable to decrypt]";
            }
        }
        
        // Xác thực chữ ký
        boolean signatureValid = false;
        if (mail.getSignature() != null) {
            signatureValid = cryptoService.verifyWithUserKey(
                mail.getBodyPlain(), 
                mail.getSignature(), 
                mail.getSender()
            );
        }
        
        // Phân tích cảm xúc
        SentimentResponse sentiment = spamDetectionService.analyzeSentiment(
            mail.getSubject(), 
            mail.getBodyPlain()
        );
        
        return MailDetailResponse.builder()
            .id(mail.getId())
            .sender(mapToUserResponse(mail.getSender()))
            .receiver(mapToUserResponse(mail.getReceiver()))
            .subject(mail.getSubject())
            .body(body)
            .bodyHtml(mail.getBodyHtml())
            .isSpam(mail.getIsSpam())
            .spamScore(mail.getSpamScore())
            .isRead(mail.getIsRead())
            .isEncrypted(mail.getIsEncrypted())
            .signature(mail.getSignature())
            .signatureValid(signatureValid)
            .createdAt(mail.getCreatedAt())
            .sentiment(sentiment.getSentiment())
            .sentimentScore(sentiment.getScore())
            .sentimentEmoji(sentiment.getEmoji())
            .externalSenderName(mail.getExternalSenderName())
            .externalAccountEmail(mail.getExternalAccountEmail())
            .threadId(mail.getThreadId())
            .parentId(mail.getParent() != null ? mail.getParent().getId() : null)
            .build();
    }
    
    /**
     * Đánh dấu đã đọc
     */
    @Transactional
    public MailResponse markAsRead(Long mailId, String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        Mail mail = mailRepository.findById(mailId)
            .orElseThrow(() -> new MailNotFoundException("Mail not found"));
        
        if (!mail.getReceiver().getId().equals(user.getId())) {
            throw new MailNotFoundException("Mail not found");
        }
        
        mail.setIsRead(true);
        mail = mailRepository.save(mail);
        
        return mapToMailResponse(mail);
    }
    
    /**
     * Đánh dấu chưa đọc
     */
    @Transactional
    public MailResponse markAsUnread(Long mailId, String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        Mail mail = mailRepository.findById(mailId)
            .orElseThrow(() -> new MailNotFoundException("Mail not found"));
        
        if (!mail.getReceiver().getId().equals(user.getId())) {
            throw new MailNotFoundException("Mail not found");
        }
        
        mail.setIsRead(false);
        mail = mailRepository.save(mail);
        
        return mapToMailResponse(mail);
    }
    
    /**
     * Xóa mail (soft delete) - xóa riêng cho sender hoặc receiver
     */
    @Transactional
    public void deleteMail(Long mailId, String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        
        Mail mail = mailRepository.findById(mailId)
            .orElseThrow(() -> new MailNotFoundException("Mail not found"));
        
        boolean isSender = mail.getSender().getId().equals(user.getId());
        boolean isReceiver = mail.getReceiver().getId().equals(user.getId());
        
        if (!isSender && !isReceiver) {
            throw new MailNotFoundException("Mail not found");
        }
        
        // Nếu là mail ngoại (External), xóa cứng để có thể sync lại hoàn toàn
        if (mail.getIsExternal()) {
            mailRepository.delete(mail);
            return;
        }
        
        // Đánh dấu xóa riêng cho từng bên (Soft delete cho nội bộ)
        if (isSender) {
            mail.setDeletedBySender(true);
        }
        if (isReceiver) {
            mail.setDeletedByReceiver(true);
        }
        
        mailRepository.save(mail);
    }
    
    /**
     * Đếm mail chưa đọc
     */
    public long countUnread(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        return mailRepository.countUnreadByUser(user);
    }
    
    private MailResponse mapToMailResponse(Mail mail) {
        return MailResponse.builder()
            .id(mail.getId())
            .sender(mapToUserResponse(mail.getSender()))
            .receiver(mapToUserResponse(mail.getReceiver()))
            .subject(mail.getSubject())
            .preview(mail.getPreview())
            .isSpam(mail.getIsSpam())
            .spamScore(mail.getSpamScore())
            .isRead(mail.getIsRead())
            .isEncrypted(mail.getIsEncrypted())
            .externalSenderName(mail.getExternalSenderName())
            .createdAt(mail.getCreatedAt())
            .build();
    }
    
    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
            .id(user.getId())
            .email(user.getEmail())
            .fullName(user.getFullName())
            .createdAt(user.getCreatedAt())
            .build();
    }
    /**
     * Delete all spam for a user
     */
    @Transactional
    public void deleteSpamByUser(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        mailRepository.deleteAllSpamByUser(user);
    }
    
    /**
     * Delete all external emails for a user
     */
    @Transactional
    public void deleteExternalMailsByUser(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found"));
        mailRepository.deleteAllExternalByReceiver(user);
    }
}
