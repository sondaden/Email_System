package sonnhuynhh.email_system.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String email;
    
    @Column(nullable = true) // Nullable for OAuth users
    private String passwordHash;
    
    @Column(length = 100)
    private String fullName;
    
    @Column(length = 20)
    @Builder.Default
    private String authProvider = "LOCAL"; // LOCAL, GOOGLE
    
    @Column(length = 255)
    private String providerId; // Google user ID
    
    @Column(columnDefinition = "TEXT")
    private String publicKey;
    
    @Column(columnDefinition = "TEXT")
    private String privateKeyEncrypted;
    
    @Builder.Default
    @Column(nullable = false)
    private Boolean isActive = true;
    
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "sender", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Mail> sentMails = new ArrayList<>();
    
    @OneToMany(mappedBy = "receiver", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Mail> receivedMails = new ArrayList<>();
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
