package ma.enset.ebankbot.clients;

import java.util.ArrayList;
import java.util.List;

/** Telegram et Discord limitent la taille d'un message : une longue réponse est envoyée en plusieurs parties. */
final class MessageSplitter {
    private MessageSplitter() {
    }

    static List<String> split(String text, int maxLength) {
        List<String> parts = new ArrayList<>();
        String rest = text == null ? "" : text.strip();
        while (rest.length() > maxLength) {
            int cut = rest.lastIndexOf('\n', maxLength);
            if (cut <= 0) {
                cut = maxLength;
            }
            parts.add(rest.substring(0, cut));
            rest = rest.substring(cut).strip();
        }
        if (!rest.isEmpty()) {
            parts.add(rest);
        }
        return parts;
    }
}
