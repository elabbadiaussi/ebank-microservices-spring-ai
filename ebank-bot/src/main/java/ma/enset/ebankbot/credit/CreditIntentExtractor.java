package ma.enset.ebankbot.credit;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/** Le modèle comprend la phrase du client, mais n'a aucun outil : il ne peut donc rien déposer lui-même. */
@Component
public class CreditIntentExtractor {
    private static final String SYSTEM_PROMPT = """
            Tu analyses le message d'un client de la banque EBank.
            action vaut DEMANDE_CREDIT s'il veut un crédit ou donne un montant ou une durée de crédit,
            SUIVI s'il demande où en sont ses demandes de crédit, AUTRE dans tous les autres cas.
            amount est le montant demandé, durationMonths la durée convertie en mois (2 ans = 24).
            Mets null quand le message ne donne pas la valeur. N'invente jamais une valeur.
            """;

    private final ChatClient chatClient;

    public CreditIntentExtractor(ChatClient.Builder builder) {
        this.chatClient = builder.defaultSystem(SYSTEM_PROMPT).build();
    }

    public CreditIntent extract(String message) {
        return chatClient.prompt().user(u -> u.text("{message}").param("message", message))
                .call().entity(CreditIntent.class);
    }
}
