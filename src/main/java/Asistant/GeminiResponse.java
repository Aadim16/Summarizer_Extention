package Asistant;
import lombok.Data;
import java.util.*;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class GeminiResponse {
    public List<Candidate> candidates;
    @Data
@JsonIgnoreProperties(ignoreUnknown = true)
    public static class Candidate{
        private Content content;
    }
    @Data
@JsonIgnoreProperties(ignoreUnknown = true)
    public static class Content{
        private List<Part> parts;
    }
    @Data
@JsonIgnoreProperties(ignoreUnknown = true)
    public static class Part{
        private String text;
    }
}
