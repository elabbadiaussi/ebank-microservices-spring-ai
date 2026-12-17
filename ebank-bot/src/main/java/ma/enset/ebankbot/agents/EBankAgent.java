package ma.enset.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class EBankAgent {
    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant de la banque EBank. Tu réponds uniquement aux questions sur les clients
            et les comptes bancaires de EBank, dans la langue de l'utilisateur.
            Utilise les outils disponibles pour obtenir les données et n'invente jamais une information.
            Si la question sort de ce domaine, ou si les outils ne donnent pas la réponse, réponds : Je ne sais pas.
            """;

    private final ChatClient chatClient;

    public EBankAgent(ChatClient.Builder builder, ChatMemory chatMemory, ToolCallbackProvider tools) {
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultToolCallbacks(tools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /** Chaque conversationId a sa propre mémoire : deux utilisateurs ne partagent jamais leur historique. */
    public String chat(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    /** Même réponse que {@link #chat}, envoyée morceau par morceau dès que le modèle la produit. */
    public Flux<String> chatStream(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
    }
}
