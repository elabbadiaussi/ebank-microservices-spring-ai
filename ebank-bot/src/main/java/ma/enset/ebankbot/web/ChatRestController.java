package ma.enset.ebankbot.web;

import lombok.RequiredArgsConstructor;
import ma.enset.ebankbot.agents.EBankAgent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ChatRestController {
    private final EBankAgent agent;

    @GetMapping(value = "/chat", produces = MediaType.TEXT_PLAIN_VALUE + ";charset=UTF-8")
    public String chat(@RequestParam String query,
                       @RequestParam(defaultValue = "web") String conversationId) {
        return agent.chat(new Prompt(query), conversationId);
    }
}
