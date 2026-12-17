package ma.enset.ebankbot.clients;

import lombok.extern.slf4j.Slf4j;
import ma.enset.ebankbot.agents.EBankAgent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/** Démarre seulement si la variable d'environnement TELEGRAM_BOT_TOKEN est définie. */
@Slf4j
@Component
@ConditionalOnExpression("!'${telegram.bot.token:}'.isBlank()")
public class TelegramBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {
    private static final int MAX_LENGTH = 4096;

    private final String token;
    private final EBankAgent agent;
    private final TelegramClient telegramClient;

    public TelegramBot(@Value("${telegram.bot.token}") String token, EBankAgent agent) {
        this.token = token;
        this.agent = agent;
        this.telegramClient = new OkHttpTelegramClient(token);
    }

    @Override
    public String getBotToken() {
        return token;
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        String chatId = update.getMessage().getChatId().toString();
        try {
            telegramClient.execute(new SendChatAction(chatId, ActionType.TYPING.toString()));
            for (String part : MessageSplitter.split(answer(update.getMessage().getText(), chatId), MAX_LENGTH)) {
                telegramClient.execute(new SendMessage(chatId, part));
            }
        } catch (TelegramApiException e) {
            log.error("Envoi Telegram impossible", e);
        }
    }

    private String answer(String query, String chatId) {
        try {
            return agent.chat(new Prompt(query), "telegram-" + chatId);
        } catch (RuntimeException e) {
            log.error("L'agent n'a pas pu répondre", e);
            return "Le service est momentanément indisponible. Réessayez plus tard.";
        }
    }
}
