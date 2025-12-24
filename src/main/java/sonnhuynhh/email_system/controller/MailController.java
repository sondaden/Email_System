package sonnhuynhh.email_system.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import sonnhuynhh.email_system.dto.request.SendMailRequest;
import sonnhuynhh.email_system.dto.response.ApiResponse;
import sonnhuynhh.email_system.dto.response.MailDetailResponse;
import sonnhuynhh.email_system.dto.response.MailResponse;
import sonnhuynhh.email_system.service.MailService;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/mails")
@RequiredArgsConstructor
public class MailController {
    
    private final MailService mailService;
    
    /**
     * Gửi mail mới
     * POST /api/mails/send
     */
    @PostMapping("/send")
    public ResponseEntity<ApiResponse<MailResponse>> sendMail(
            @Valid @RequestBody SendMailRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        MailResponse mail = mailService.sendMail(request, userDetails.getUsername());
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(ApiResponse.success("Mail sent successfully", mail));
    }
    
    /**
     * Lấy inbox
     * GET /api/mails/inbox
     */
    @GetMapping("/inbox")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getInbox(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        Page<MailResponse> mails = mailService.getInbox(userDetails.getUsername(), page, size);
        return ResponseEntity.ok(ApiResponse.success(pageToMap(mails)));
    }
    
    /**
     * Lấy mail đã gửi
     * GET /api/mails/sent
     */
    @GetMapping("/sent")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSentMails(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        Page<MailResponse> mails = mailService.getSentMails(userDetails.getUsername(), page, size);
        return ResponseEntity.ok(ApiResponse.success(pageToMap(mails)));
    }
    
    /**
     * Lấy spam mails
     * GET /api/mails/spam
     */
    @GetMapping("/spam")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSpamMails(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        Page<MailResponse> mails = mailService.getSpamMails(userDetails.getUsername(), page, size);
        return ResponseEntity.ok(ApiResponse.success(pageToMap(mails)));
    }
    
    /**
     * Lấy chi tiết mail
     * GET /api/mails/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MailDetailResponse>> getMailDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        MailDetailResponse mail = mailService.getMailDetail(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(mail));
    }
    
    /**
     * Đánh dấu đã đọc
     * PUT /api/mails/{id}/read
     */
    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<MailResponse>> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        MailResponse mail = mailService.markAsRead(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Marked as read", mail));
    }
    
    /**
     * Đánh dấu chưa đọc
     * PUT /api/mails/{id}/unread
     */
    @PutMapping("/{id}/unread")
    public ResponseEntity<ApiResponse<MailResponse>> markAsUnread(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        MailResponse mail = mailService.markAsUnread(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Marked as unread", mail));
    }
    
    /**
     * Xóa mail
     * DELETE /api/mails/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteMail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        mailService.deleteMail(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Mail deleted", null));
    }
    
    /**
     * Đếm mail chưa đọc
     * GET /api/mails/unread-count
     */
    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount(
            @AuthenticationPrincipal UserDetails userDetails) {
        long count = mailService.countUnread(userDetails.getUsername());
        Map<String, Long> result = Map.of("count", count);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
    
    @DeleteMapping("/spam/clear")
    public ResponseEntity<ApiResponse<Void>> clearSpam(Authentication authentication) {
        mailService.deleteSpamByUser(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("All spam cleared successfully", null));
    }
    
    @DeleteMapping("/external/clear")
    public ResponseEntity<ApiResponse<Void>> clearExternal(Authentication authentication) {
        mailService.deleteExternalMailsByUser(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("All external emails cleared successfully", null));
    }
    
    private Map<String, Object> pageToMap(Page<MailResponse> page) {
        Map<String, Object> map = new HashMap<>();
        map.put("content", page.getContent());
        map.put("totalElements", page.getTotalElements());
        map.put("totalPages", page.getTotalPages());
        map.put("page", page.getNumber());
        map.put("size", page.getSize());
        return map;
    }
}
