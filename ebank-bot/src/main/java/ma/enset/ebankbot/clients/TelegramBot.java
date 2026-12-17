package ma.enset.ebankbot.clients;

import lombok.extern.slf4j.Slf4j;
import ma.enset.ebankbot.credit.CreditConversation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.List;

/**
 * Démarre seulement si la variable d'environnement TELEGRAM_BOT_TOKEN est définie.
 * L'identifiant de l'expéditeur vient de Telegram, jamais du texte du message.
 */
@Slf4j
@Component
@ConditionalOnExpression("!'${telegram.bot.token:}'.isBlank()")
public class TelegramBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {
    private static final int MAX_LENGTH = 4096;
    private static final String CONFIRM = "confirmer:";
    private static final String CANCEL = "annuler";

    private final String token;
    private final CreditConversation conversation;
    private final TelegramClient telegramClient;

    public TelegramBot(@Value("${telegram.bot.token}") String token, CreditConversation conversation) {
        this.token = token;
        this.conversation = conversation;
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
        try {
            if (update.hasCallbackQuery()) {
                onButton(update.getCallbackQuery());
            } else if (update.hasMessage() && update.getMessage().hasText()) {
                onText(update.getMessage());
            }
        } catch (TelegramApiException e) {
            log.error("Envoi Telegram impossible", e);
        }
    }

    private void onText(Message message) throws TelegramApiException {
        String chatId = message.getChatId().toString();
        if (!message.isUserMessage()) {
            telegramClient.execute(new SendMessage(chatId, "Pour protéger vos données, écrivez-moi en privé."));
            return;
        }
        telegramClient.execute(new SendChatAction(chatId, ActionType.TYPING.toString()));
        send(chatId, conversation.onMessage(message.getFrom().getId(), message.getText()));
    }

    private void onButton(CallbackQuery button) throws TelegramApiException {
        telegramClient.execute(new AnswerCallbackQuery(button.getId()));
        long userId = button.getFrom().getId();
        String data = String.valueOf(button.getData());
        // Les boutons n'existent que dans une conversation privée, où l'identifiant du chat est celui du client
        send(String.valueOf(userId), data.startsWith(CONFIRM)
                ? conversation.confirm(userId, data.substring(CONFIRM.length()))
                : conversation.cancel(userId));
    }

    private void send(String chatId, CreditConversation.Reply reply) throws TelegramApiException {
        for (String part : MessageSplitter.split(reply.text(), MAX_LENGTH)) {
            SendMessage message = new SendMessage(chatId, part);
            if (reply.confirmationId() != null) {
                message.setReplyMarkup(new InlineKeyboardMarkup(List.of(new InlineKeyboardRow(
                        button("Confirmer", CONFIRM + reply.confirmationId()), button("Annuler", CANCEL)))));
            }
            telegramClient.execute(message);
        }
    }

    private static InlineKeyboardButton button(String text, String data) {
        return InlineKeyboardButton.builder().text(text).callbackData(data).build();
    }
}
