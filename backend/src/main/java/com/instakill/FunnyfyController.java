package com.instakill;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class FunnyfyController {

    @Value("${local.llm.url}")
    private String llmUrl;

    @Value("${local.llm.model:google/gemma-3-270m}")
    private String llmModel;

    private final RestTemplate restTemplate;

    public FunnyfyController() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restTemplate = new RestTemplate(factory);
    }

    @PostMapping("/funnyfy")
    @SuppressWarnings("unchecked")
    public ResponseEntity<?> funnyfy(@RequestBody Map<String, String> payload) {
        String text = payload.get("text");
        if (text == null || text.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Please write some text first."));
        }

        Map<String, Object> requestBody = Map.of(
                "model", llmModel,
                "messages", List.of(
                        Map.of("role", "system", "content",
                                "Rewrite the user's social media post to be funny and sarcastic. Output ONLY the rewritten post, nothing else."),
                        Map.of("role", "user", "content", "Rewrite this post to be funny: \"I am studying for my exam.\""),
                        Map.of("role", "assistant", "content", "Currently staring at my notes hoping knowledge transfers via osmosis before tomorrow's exam. 😭📚"),
                        Map.of("role", "user", "content", "Rewrite this post to be funny: \"" + text + "\"")
                ),
                "temperature", 0.8,
                "max_tokens", 150,
                "stream", false
        );

        try {
            Map<String, Object> response = restTemplate.postForObject(llmUrl, requestBody, Map.class);

            if (response != null && response.containsKey("choices")) {
                List choices = (List) response.get("choices");
                if (!choices.isEmpty()) {
                    Map firstChoice = (Map) choices.get(0);
                    Map message = (Map) firstChoice.get("message");
                    String funnyText = message.get("content").toString().trim();
                    return ResponseEntity.ok(Map.of("funnyText", funnyText));
                }
            }
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "Invalid response from local LLM."));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Local AI server is unavailable. Make sure LM Studio is running on port 12345."));
        }
    }
}