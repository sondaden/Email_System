package sonnhuynhh.email_system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpamCheckResponse {
    private Boolean isSpam;
    private Double spamScore;
    private Double confidence;
}
