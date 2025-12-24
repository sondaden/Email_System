package sonnhuynhh.email_system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SentimentResponse {
    private String sentiment;     // POSITIVE, NEGATIVE, NEUTRAL
    private Double score;         // -1.0 to 1.0
    private Double confidence;
    private List<String> positiveWords;
    private List<String> negativeWords;
    private String emoji;
}
