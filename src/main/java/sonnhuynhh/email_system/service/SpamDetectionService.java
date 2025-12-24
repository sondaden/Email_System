package sonnhuynhh.email_system.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import sonnhuynhh.email_system.dto.response.SpamCheckResponse;

@Service
@RequiredArgsConstructor
@Slf4j
public class SpamDetectionService {
    
    @Value("${ai.service.url}")
    private String aiServiceUrl;
    
    private final WebClient.Builder webClientBuilder;
    
    /**
     * Gọi AI Service để kiểm tra spam
     * Nếu AI service không available, sử dụng rule-based fallback
     */
    public SpamCheckResponse checkSpam(String subject, String body) {
        try {
            return webClientBuilder.build()
                .post()
                .uri(aiServiceUrl + "/api/spam/check")
                .bodyValue(new SpamCheckRequest(subject, body))
                .retrieve()
                .bodyToMono(SpamCheckResponse.class)
                .block();
        } catch (Exception e) {
            log.warn("AI Service not available, using fallback spam detection: {}", e.getMessage());
            return fallbackSpamCheck(subject, body);
        }
    }
    
    /**
     * Fallback spam detection dựa trên từ khóa
     */
    private SpamCheckResponse fallbackSpamCheck(String subject, String body) {
        String content = (subject + " " + body).toLowerCase();
        
        String[] spamKeywords = {
            "free", "winner", "congratulations", "click here", "urgent",
            "limited time", "act now", "million dollars", "lottery",
            "prize", "viagra", "casino", "bet", "gambling",
            "cheap", "discount", "offer expires", "no obligation",
            "risk free", "guarantee", "credit card", "wire transfer",
            "nigerian", "prince", "inheritance", "make money fast"
        };
        
        int spamScore = 0;
        for (String keyword : spamKeywords) {
            if (content.contains(keyword)) {
                spamScore += 15;
            }
        }
        
        // Kiểm tra các pattern spam khác
        if (content.contains("!!!") || content.contains("$$$")) {
            spamScore += 20;
        }
        if (content.toUpperCase().equals(content) && content.length() > 20) {
            spamScore += 25; // Toàn chữ hoa
        }
        if (content.matches(".*\\d{10,}.*")) {
            spamScore += 10; // Nhiều số
        }
        
        double normalizedScore = Math.min(spamScore / 100.0, 1.0);
        boolean isSpam = normalizedScore >= 0.5;
        
        return SpamCheckResponse.builder()
            .isSpam(isSpam)
            .spamScore(normalizedScore)
            .confidence(0.7) // Độ tin cậy thấp hơn do dùng fallback
            .build();
    }
    
    // Inner class for request
    private record SpamCheckRequest(String subject, String body) {}
}
