package sonnhuynhh.email_system.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import sonnhuynhh.email_system.dto.request.LoginRequest;
import sonnhuynhh.email_system.dto.request.RegisterRequest;
import sonnhuynhh.email_system.dto.request.GoogleTokenRequest;
import sonnhuynhh.email_system.dto.response.ApiResponse;
import sonnhuynhh.email_system.dto.response.AuthResponse;
import sonnhuynhh.email_system.dto.response.UserResponse;
import sonnhuynhh.email_system.service.AuthService;
import sonnhuynhh.email_system.service.OAuth2Service;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final AuthService authService;
    private final OAuth2Service oAuth2Service;
    
    /**
     * Đăng ký tài khoản mới
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(ApiResponse.success("Registration successful", response));
    }
    
    /**
     * Đăng nhập
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }
    
    /**
     * Lấy thông tin user hiện tại
     * GET /api/auth/me
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(
            @AuthenticationPrincipal UserDetails userDetails) {
        UserResponse user = authService.getCurrentUser(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(user));
    }
    
    /**
     * Đăng xuất (phía client xóa token)
     * POST /api/auth/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ResponseEntity.ok(ApiResponse.success("Logout successful", null));
    }
    
    /**
     * Đăng nhập bằng Google OAuth2
     * POST /api/auth/google
     */
    @PostMapping("/google")
    public ResponseEntity<ApiResponse<AuthResponse>> googleLogin(
            @Valid @RequestBody GoogleTokenRequest request) {
        AuthResponse response = oAuth2Service.authenticateWithGoogle(request);
        return ResponseEntity.ok(ApiResponse.success("Google login successful", response));
    }
}
