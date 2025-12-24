package sonnhuynhh.email_system;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import sonnhuynhh.email_system.model.Mail;
import sonnhuynhh.email_system.model.User;
import sonnhuynhh.email_system.repository.MailRepository;
import sonnhuynhh.email_system.repository.UserRepository;
import sonnhuynhh.email_system.service.CryptoService;
import sonnhuynhh.email_system.service.SpamDetectionService;

import java.security.KeyPair;
import java.util.Base64;

@SpringBootApplication
@RequiredArgsConstructor
@Slf4j
public class EmailsytemApplication {

	public static void main(String[] args) {
		SpringApplication.run(EmailsytemApplication.class, args);
	}

	@Bean
	CommandLineRunner initData(
			UserRepository userRepository,
			MailRepository mailRepository,
			PasswordEncoder passwordEncoder,
			CryptoService cryptoService,
			SpamDetectionService spamDetectionService) {
		
		return args -> {
			// Skip if data already exists
			if (userRepository.count() > 0) {
				log.info("Sample data already exists, skipping initialization.");
				return;
			}
			
			log.info("Initializing sample data...");
			
			// Tạo user 1
			KeyPair keyPair1 = cryptoService.generateKeyPair();
			User user1 = User.builder()
				.email("john@example.com")
				.passwordHash(passwordEncoder.encode("password123"))
				.fullName("John Doe")
				.publicKey(Base64.getEncoder().encodeToString(keyPair1.getPublic().getEncoded()))
				.privateKeyEncrypted(Base64.getEncoder().encodeToString(keyPair1.getPrivate().getEncoded()))
				.isActive(true)
				.build();
			user1 = userRepository.save(user1);
			
			// Tạo user 2
			KeyPair keyPair2 = cryptoService.generateKeyPair();
			User user2 = User.builder()
				.email("jane@example.com")
				.passwordHash(passwordEncoder.encode("password123"))
				.fullName("Jane Smith")
				.publicKey(Base64.getEncoder().encodeToString(keyPair2.getPublic().getEncoded()))
				.privateKeyEncrypted(Base64.getEncoder().encodeToString(keyPair2.getPrivate().getEncoded()))
				.isActive(true)
				.build();
			user2 = userRepository.save(user2);
			
			// Tạo sample mails
			Mail mail1 = Mail.builder()
				.sender(user1)
				.receiver(user2)
				.subject("Welcome to Email System!")
				.bodyPlain("Hi Jane, Welcome to our new email system. This is a test email.")
				.signature(cryptoService.signWithUserKey("Hi Jane, Welcome to our new email system. This is a test email.", user1))
				.spamScore(0.1)
				.isSpam(false)
				.isRead(false)
				.build();
			mailRepository.save(mail1);
			
			Mail mail2 = Mail.builder()
				.sender(user2)
				.receiver(user1)
				.subject("Re: Welcome to Email System!")
				.bodyPlain("Hi John, Thanks for the welcome message. Looking forward to using this system.")
				.signature(cryptoService.signWithUserKey("Hi John, Thanks for the welcome message. Looking forward to using this system.", user2))
				.spamScore(0.05)
				.isSpam(false)
				.isRead(false)
				.build();
			mailRepository.save(mail2);
			
			// Tạo spam mail để test
			Mail spamMail = Mail.builder()
				.sender(user1)
				.receiver(user2)
				.subject("FREE WINNER!!! Congratulations!!!")
				.bodyPlain("Congratulations! You have won $1,000,000! Click here to claim your prize! Act now! Limited time offer!")
				.signature(cryptoService.signWithUserKey("Congratulations! You have won $1,000,000! Click here to claim your prize! Act now! Limited time offer!", user1))
				.spamScore(0.85)
				.isSpam(true)
				.isRead(false)
				.build();
			mailRepository.save(spamMail);
			
			log.info("Sample data initialized successfully!");
			log.info("Test accounts:");
			log.info("  - john@example.com / password123");
			log.info("  - jane@example.com / password123");
		};
	}
}

