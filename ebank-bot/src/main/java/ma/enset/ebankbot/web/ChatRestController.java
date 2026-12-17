package ma.enset.ebankbot.web;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.ebankbot.agents.EBankAgent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@Slf4j
public class ChatRestController {
    private final EBankAgent agent;

    @GetMapping(value = "/chat", produces = MediaType.TEXT_PLAIN_VALUE + ";charset=UTF-8")
    public String chat(@RequestParam String query,
                       @RequestParam(defaultValue = "web") String conversationId) {
        return agent.chat(new Prompt(query), conversationId);
    }

    /** Le texte est placé dans un objet JSON, car le format SSE supprime l'espace au début des données. */
    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Map<String, String>>> chatStream(
            @RequestParam String query,
            @RequestParam(defaultValue = "web") String conversationId) {
        return agent.chatStream(new Prompt(query), conversationId)
                .map(text -> event("message", text))
                .onErrorResume(e -> {
                    log.error("L'agent n'a pas pu répondre", e);
                    return Flux.just(event("failure", "Le service est momentanément indisponible."));
                })
                .concatWithValues(event("done", ""));
    }

    private static ServerSentEvent<Map<String, String>> event(String name, String text) {
        return ServerSentEvent.<Map<String, String>>builder(Map.of("text", text)).event(name).build();
    }
}
