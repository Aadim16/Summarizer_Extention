package Asistant;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ResearchService {

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public ResearchService(
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper) {

        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    public String processContent(ResearchRequest request) {

        String prompt = buildPrompt(request);

        Map<String, Object> requestBody = Map.of(
            "contents", new Object[]{
                Map.of(
                    "parts", new Object[]{
                        Map.of("text", prompt)
                    }
                )
            }
        );

        String fullUrl = geminiApiUrl + "?key=" + geminiApiKey;
        log.info("Calling Gemini API, operation={}", request.getOperation());

        try {

            String response = webClient.post()
                    .uri(fullUrl)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            log.debug("Gemini raw response: {}", response);
            return extractTextFromResponse(response);

        } catch (WebClientResponseException e) {

            // Gemini returned a 4xx/5xx — surface the actual Gemini error body
            log.error("Gemini API error {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException(
                "Gemini API returned " + e.getStatusCode()
                + ": " + e.getResponseBodyAsString()
            );

        } catch (Exception e) {

            log.error("Failed to call Gemini API", e);
            throw new RuntimeException("Failed to call Gemini API: " + e.getMessage(), e);
        }
    }

    private String extractTextFromResponse(String response) {

        try {

            GeminiResponse geminiResponse =
                    objectMapper.readValue(response, GeminiResponse.class);

            if (geminiResponse.getCandidates() != null
                    && !geminiResponse.getCandidates().isEmpty()) {

                GeminiResponse.Candidate firstCandidate =
                        geminiResponse.getCandidates().get(0);

                if (firstCandidate.getContent() != null
                        && firstCandidate.getContent().getParts() != null
                        && !firstCandidate.getContent().getParts().isEmpty()) {

                    return firstCandidate
                            .getContent()
                            .getParts()
                            .get(0)
                            .getText();
                }
            }

            log.warn("Gemini response had no candidates: {}", response);
            return "No response generated.";

        } catch (Exception e) {

            log.error("Failed to parse Gemini response: {}", response, e);
            throw new RuntimeException("Failed to parse Gemini response: " + e.getMessage(), e);
        }
    }

    private String buildPrompt(ResearchRequest request) {

        StringBuilder prompt = new StringBuilder();

        switch (request.getOperation()) {

            case "summarize":
                prompt.append(
                    "Provide a clear and concise summary " +
                    "of the following content. " +
                    "Include all important points.\n\n"
                );
                break;

            case "Suggest":
                prompt.append(
                    "Based on the following content, " +
                    "suggest related topics, books, " +
                    "and learning resources.\n\n"
                );
                break;

            default:
                throw new IllegalArgumentException(
                    "Invalid operation: " + request.getOperation()
                );
        }

        prompt.append(request.getContent());
        return prompt.toString();
    }
}
