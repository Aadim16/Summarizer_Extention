package Asistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/research")
@CrossOrigin(origins = "*")
public class ResearchController {

    private final ResearchService researchService;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    private final WebClient webClient;

    public ResearchController(ResearchService researchService, WebClient.Builder webClientBuilder) {
        this.researchService = researchService;
        this.webClient = webClientBuilder.build();
    }

    @PostMapping("/process")
    public ResponseEntity<String> processContent(@RequestBody ResearchRequest request) {
        try {
            if (request.getContent() == null || request.getContent().isBlank())
                return ResponseEntity.badRequest().body("Error: 'content' is required.");
            if (request.getOperation() == null || request.getOperation().isBlank())
                return ResponseEntity.badRequest().body("Error: 'operation' is required.");

            String result = researchService.processContent(request);
            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException e) {
            log.warn("Invalid request: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        } catch (Exception e) {
            log.error("Failed to process request", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error: " + e.getMessage());
        }
    }

    /** Visit http://localhost:8080/api/research/config to see exactly what URL and key Spring loaded */
    @GetMapping("/config")
    public ResponseEntity<String> config() {
        String maskedKey = geminiApiKey.length() > 8
            ? geminiApiKey.substring(0, 8) + "****"
            : "TOO_SHORT";
        return ResponseEntity.ok(
            "URL: " + geminiApiUrl + "\n" +
            "Key starts with: " + maskedKey + "\n" +
            "Full URL that will be called: " + geminiApiUrl + "?key=" + maskedKey
        );
    }

    /** GET http://localhost:8080/api/research/test-key to do a live Gemini test */
    @GetMapping("/test-key")
    public ResponseEntity<String> testKey() {
        String fullUrl = geminiApiUrl + "?key=" + geminiApiKey;
        try {
            var requestBody = java.util.Map.of(
                "contents", new Object[]{
                    java.util.Map.of("parts", new Object[]{
                        java.util.Map.of("text", "Say hello in one word.")
                    })
                }
            );
            String response = webClient.post()
                    .uri(fullUrl)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            return ResponseEntity.ok("SUCCESS:\n" + response);
        } catch (org.springframework.web.reactive.function.client.WebClientResponseException e) {
            return ResponseEntity.status(e.getStatusCode())
                    .body("FAILED\nURL: " + geminiApiUrl + "?key=" + geminiApiKey.substring(0,8) + "****"
                        + "\nGemini says: " + e.getResponseBodyAsString());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("FAILED: " + e.getMessage());
        }
    }
}
