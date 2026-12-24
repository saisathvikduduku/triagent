package com.triagent.chat;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatClient chatClient;

    public ChatController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public record ChatRequest(@NotBlank @Size(max = 2000) String question) {}

    public record ChatResponse(String answer) {}

    /** Blocking call: returns the full answer at once. */
    @PostMapping
    public ChatResponse ask(@Valid @RequestBody ChatRequest request) {
        String answer = chatClient.prompt()
                .user(request.question())
                .call()
                .content();
        return new ChatResponse(answer);
    }

    /** Streaming call (Server-Sent Events). Each token is sent as JSON {"t":"..."}
     *  so leading spaces and newlines survive the SSE format. */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<Map<String, String>> stream(@RequestParam @NotBlank @Size(max = 2000) String question) {
        return chatClient.prompt()
                .user(question)
                .stream()
                .content()
                .map(token -> Map.of("t", token));
    }
}
