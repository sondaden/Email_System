package sonnhuynhh.email_system.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sonnhuynhh.email_system.model.ExternalEmailAccount;
import sonnhuynhh.email_system.model.User;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExternalEmailAccountRepository extends JpaRepository<ExternalEmailAccount, Long> {
    
    List<ExternalEmailAccount> findByUser(User user);
    
    List<ExternalEmailAccount> findByUserAndIsActiveTrue(User user);
    
    Optional<ExternalEmailAccount> findByUserAndExternalEmail(User user, String externalEmail);
    
    List<ExternalEmailAccount> findByIsActiveTrue();
    
    boolean existsByUserAndExternalEmail(User user, String externalEmail);
}
