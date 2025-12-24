package sonnhuynhh.email_system.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import sonnhuynhh.email_system.dto.request.DecryptRequest;
import sonnhuynhh.email_system.dto.request.EncryptRequest;
import sonnhuynhh.email_system.dto.response.ApiResponse;
import sonnhuynhh.email_system.model.User;
import sonnhuynhh.email_system.service.AuthService;
import sonnhuynhh.email_system.service.CryptoService;

import java.security.KeyPair;
import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/crypto")
@RequiredArgsConstructor
public class CryptoController {
    
    private final CryptoService cryptoService;
    private final AuthService authService;
    
    /**
     * Mã hóa nội dung
     * POST /api/crypto/encrypt
     */
    @PostMapping("/encrypt")
    public ResponseEntity<ApiResponse<Map<String, String>>> encrypt(
            @Valid @RequestBody EncryptRequest request) {
        String encrypted = cryptoService.encrypt(request.getContent());
        return ResponseEntity.ok(ApiResponse.success(Map.of("encrypted", encrypted)));
    }
    
    /**
     * Giải mã nội dung
     * POST /api/crypto/decrypt
     */
    @PostMapping("/decrypt")
    public ResponseEntity<ApiResponse<Map<String, String>>> decrypt(
            @Valid @RequestBody DecryptRequest request) {
        String decrypted = cryptoService.decrypt(request.getEncrypted());
        return ResponseEntity.ok(ApiResponse.success(Map.of("content", decrypted)));
    }
    
    /**
     * Ký số nội dung
     * POST /api/crypto/sign
     */
    @PostMapping("/sign")
    public ResponseEntity<ApiResponse<Map<String, String>>> sign(
            @RequestBody Map<String, String> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        User user = authService.getUserByEmail(userDetails.getUsername());
        String signature = cryptoService.signWithUserKey(request.get("content"), user);
        return ResponseEntity.ok(ApiResponse.success(Map.of("signature", signature)));
    }
    
    /**
     * Xác thực chữ ký
     * POST /api/crypto/verify
     */
    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verify(
            @RequestBody Map<String, String> request) {
        String content = request.get("content");
        String signature = request.get("signature");
        String senderEmail = request.get("senderEmail");
        
        User sender = authService.getUserByEmail(senderEmail);
        boolean valid = cryptoService.verifyWithUserKey(content, signature, sender);
        
        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "valid", valid,
            "message", valid ? "Signature is valid" : "Signature is invalid"
        )));
    }
    
    /**
     * Tạo cặp khóa RSA mới
     * POST /api/crypto/generate-keys
     */
    @PostMapping("/generate-keys")
    public ResponseEntity<ApiResponse<Map<String, String>>> generateKeys() {
        KeyPair keyPair = cryptoService.generateKeyPair();
        
        String publicKey = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        String privateKey = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
        
        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "publicKey", publicKey,
            "privateKey", privateKey
        )));
    }
}
