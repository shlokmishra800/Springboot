package com.research_assistant;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

@Service
public class ResearchService {

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public ResearchService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    public Mono<String> processRequest(ResearchRequest request) {
        if (geminiApiKey == null || geminiApiKey.trim().isEmpty() || geminiApiKey.contains("${GEMINI_API_KEY}")) {
            return Mono.just(getFallbackSummary(request));
        }

        String prompt = buildPrompt(request);

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                        })
                }
        );

        return callGeminiApi(geminiApiUrl, requestBody)
                .onErrorResume(e -> {
                    String fallbackUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.6-flash:generateContent";
                    return callGeminiApi(fallbackUrl, requestBody);
                })
                .onErrorResume(e -> Mono.just("Error calling Gemini API: " + e.getMessage()));
    }

    private Mono<String> callGeminiApi(String targetUrl, Map<String, Object> requestBody) {
        return webClient.post()
                .uri(targetUrl + "?key=" + geminiApiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .map(this::extractTextFromResponse);
    }

    private String getFallbackSummary(ResearchRequest request) {
        String content = request.getContent() != null ? request.getContent() : "";
        String operation = request.getOperation() != null ? request.getOperation() : "";

        String[] sentences = content.split("[.!?]+");
        java.util.List<String> keyPoints = new java.util.ArrayList<>();
        for (String sentence : sentences) {
            String trimmed = sentence.trim();
            if (trimmed.length() > 15) {
                keyPoints.add("• " + trimmed + ".");
            }
            if (keyPoints.size() >= 5) {
                break;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("[Notice: GEMINI_API_KEY is not configured in environment or .env. Showing local heuristic summary.]\n\n");
        sb.append("Operation: ").append(operation.toUpperCase()).append("\n\n");
        if (!keyPoints.isEmpty()) {
            sb.append("Key points extracted:\n");
            for (String kp : keyPoints) {
                sb.append(kp).append("\n");
            }
        } else {
            sb.append("Content:\n").append(content);
        }
        return sb.toString();
    }


    private String extractTextFromResponse(String response) {
        try {
            GeminiResponse geminiResponse = objectMapper.readValue(response, GeminiResponse.class);

            if (geminiResponse.getCandidates() != null && !geminiResponse.getCandidates().isEmpty()) {
                GeminiResponse.Candidate firstCandidate = geminiResponse.getCandidates().get(0);

                if (firstCandidate.getContent() != null &&
                        firstCandidate.getContent().getParts() != null &&
                        !firstCandidate.getContent().getParts().isEmpty()) {
                    return firstCandidate.getContent().getParts().get(0).getText();
                }
            }
            return "No content found in Gemini response.";
        } catch (Exception e) {
            return "Error parsing Gemini response: " + e.getMessage();
        }
    }

    private String buildPrompt(ResearchRequest request) {
        StringBuilder prompt = new StringBuilder();

        String operation = request.getOperation() != null ? request.getOperation() : "";
        switch (operation) {
            case "summarize":
                prompt.append("Provide a clean and concise summary of the following text:\n\n");
                break;
            case "suggest":
                prompt.append("Suggest related topics and further reading:\n\n");
                break;
            case "analyze":
                prompt.append("Analyze and provide key insights:\n\n");
                break;
            case "translate":
                prompt.append("Translate into English:\n\n");
                break;
            default:
                prompt.append("Process the following text:\n\n");
                break;
        }

        String content = request.getContent() != null ? request.getContent() : "";
        prompt.append(content);
        return prompt.toString();
    }
}
