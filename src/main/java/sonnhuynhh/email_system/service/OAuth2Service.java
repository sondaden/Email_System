package sonnhuynhh.email_system.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sonnhuynhh.email_system.dto.request.GoogleTokenRequest;
import sonnhuynhh.email_system.dto.response.AuthResponse;
import sonnhuynhh.email_system.dto.response.UserResponse;
import sonnhuynhh.email_system.model.User;
import sonnhuynhh.email_system.repository.UserRepository;
import sonnhuynhh.email_system.security.JwtService;
import sonnhuynhh.email_system.security.UserDetailsServiceImpl;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Collections;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OAuth2Service {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;

    @Value("${google.client.id}")
    private String googleClientId;

    @Transactional
    public AuthResponse authenticateWithGoogle(GoogleTokenRequest request) {
        try {
            // Verify Google ID Token
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(Collections.singletonList(googleClientId))
                    .build();

            GoogleIdToken idToken = verifier.verify(request.getCredential());
            
            if (idToken == null) {
                throw new RuntimeException("Invalid Google ID token");
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            
            String googleId = payload.getSubject();
            String email = payload.getEmail();
            String fullName = (String) payload.get("name");
            
            log.info("Google login for email: {}", email);

            // Find or create user
            Optional<User> existingUser = userRepository.findByEmail(email);
            User user;

            if (existingUser.isPresent()) {
                user = existingUser.get();
                // Update provider info if user previously registered with email/password
                if ("LOCAL".equals(user.getAuthProvider())) {
                    user.setAuthProvider("GOOGLE");
                    user.setProviderId(googleId);
                    user = userRepository.save(user);
                }
            } else {
                // Create new user from Google
                KeyPair keyPair = generateKeyPair();
                
                user = User.builder()
                        .email(email)
                        .fullName(fullName)
                        .authProvider("GOOGLE")
                        .providerId(googleId)
                        .passwordHash("OAUTH2_" + java.util.UUID.randomUUID().toString()) // Unusable password for OAuth users
                        .publicKey(Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded()))
                        .privateKeyEncrypted(Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded()))
                        .isActive(true)
                        .build();
                
                user = userRepository.save(user);
                log.info("Created new user from Google: {}", email);
            }

            // Generate JWT tokens
            UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
            String token = jwtService.generateToken(userDetails);
            String refreshToken = jwtService.generateRefreshToken(userDetails);

            return AuthResponse.builder()
                    .token(token)
                    .refreshToken(refreshToken)
                    .user(mapToUserResponse(user))
                    .build();

        } catch (Exception e) {
            log.error("Google authentication failed", e);
            throw new RuntimeException("Google authentication failed: " + e.getMessage());
        }
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private KeyPair generateKeyPair() {
        try {
            KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
            keyGen.initialize(2048);
            return keyGen.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Failed to generate RSA key pair", e);
        }
    }
}
