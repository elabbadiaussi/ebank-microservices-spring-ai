package ma.enset.ebankbot.clients;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import ma.enset.ebankbot.agents.EBankAgent;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executors;

/** Démarre seulement si la variable d'environnement DISCORD_BOT_TOKEN est définie. */
@Slf4j
@Component
@ConditionalOnExpression("!'${discord.bot.token:}'.isBlank()")
public class DiscordBot extends ListenerAdapter {
    private static final int MAX_LENGTH = 2000;

    private final String token;
    private final EBankAgent agent;
    private JDA jda;

    public DiscordBot(@Value("${discord.bot.token}") String token, EBankAgent agent) {
        this.token = token;
        this.agent = agent;
    }

    @PostConstruct
    void connect() {
        // Une réponse de l'agent peut prendre du temps : elle ne doit pas bloquer la connexion à Discord
        jda = JDABuilder.createLight(token, GatewayIntent.GUILD_MESSAGES, GatewayIntent.DIRECT_MESSAGES,
                        GatewayIntent.MESSAGE_CONTENT)
                .setEventPool(Executors.newVirtualThreadPerTaskExecutor(), true)
                .addEventListeners(this)
                .build();
    }

    @PreDestroy
    void disconnect() {
        jda.shutdown();
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        String query = event.getMessage().getContentDisplay();
        // Sans ce test, le bot répondrait à ses propres messages
        if (event.getAuthor().isBot() || query.isBlank()) {
            return;
        }
        event.getChannel().sendTyping().queue();
        String conversationId = "discord-" + event.getChannel().getId() + "-" + event.getAuthor().getId();
        for (String part : MessageSplitter.split(answer(query, conversationId), MAX_LENGTH)) {
            event.getChannel().sendMessage(part).queue();
        }
    }

    private String answer(String query, String conversationId) {
        try {
            return agent.chat(new Prompt(query), conversationId);
        } catch (RuntimeException e) {
            log.error("L'agent n'a pas pu répondre", e);
            return "Le service est momentanément indisponible. Réessayez plus tard.";
        }
    }
}
