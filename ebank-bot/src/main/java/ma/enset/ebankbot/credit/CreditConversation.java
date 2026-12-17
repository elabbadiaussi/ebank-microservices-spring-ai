package ma.enset.ebankbot.credit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Parcours de crédit sur Telegram : association du compte, montant, durée, récapitulatif, confirmation.
 * Le modèle sert seulement à comprendre les phrases. Le dépôt dépend de la confirmation du client, vérifiée ici.
 * Le brouillon reste en mémoire : un échange interrompu ne crée aucune demande.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CreditConversation {
    private static final String HELP = """
            Je peux vous aider à :
            • demander un crédit, par exemple « je veux 50000 sur 24 mois » (/credit)
            • suivre vos demandes (/demandes)""";
    private static final String LINK_HELP = "Votre compte Telegram n'est pas encore associé à EBank. "
            + "Connectez-vous à EBank, ouvrez « Mes crédits », créez un code, puis envoyez ici : /start VOTRE_CODE";
    private static final String UNAVAILABLE = "Le service de crédit est momentanément indisponible. ";
    private static final Set<String> YES = Set.of("oui", "confirmer", "je confirme");
    private static final Set<String> NO = Set.of("non", "annuler", "/annuler");

    private final CreditIntentExtractor intentExtractor;
    private final CreditMcpClient creditClient;
    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();

    /** confirmationId est rempli quand le message doit proposer les boutons Confirmer et Annuler. */
    public record Reply(String text, String confirmationId) {
        static Reply of(String text) {
            return new Reply(text, null);
        }
    }

    private record Draft(BigDecimal amount, Integer durationMonths, String confirmationId) {
        static final Draft EMPTY = new Draft(null, null, null);

        /** Toute modification donne un nouveau récapitulatif, donc une nouvelle confirmation à obtenir. */
        Draft with(BigDecimal newAmount, Integer newDuration) {
            BigDecimal a = newAmount == null ? amount : newAmount;
            Integer d = newDuration == null ? durationMonths : newDuration;
            return new Draft(a, d, a == null || d == null ? null : UUID.randomUUID().toString());
        }
    }

    public Reply onMessage(long userId, String message) {
        String text = message.strip();
        String lower = text.toLowerCase(Locale.ROOT);
        Draft draft = drafts.get(userId);
        try {
            if (lower.startsWith("/start")) {
                return start(userId, text.substring("/start".length()).strip());
            }
            if (lower.equals("/demandes")) {
                return track(userId);
            }
            if (lower.equals("/credit")) {
                return updateDraft(userId, null, null, null);
            }
            if (draft != null && NO.contains(lower)) {
                return cancel(userId);
            }
            if (draft != null && draft.confirmationId() != null && YES.contains(lower)) {
                return confirm(userId, draft.confirmationId());
            }
            if (draft != null && draft.confirmationId() == null && text.replace(" ", "").matches("\\d{1,9}")) {
                int number = Integer.parseInt(text.replace(" ", ""));
                return draft.amount() == null
                        ? updateDraft(userId, draft, BigDecimal.valueOf(number), null)
                        : updateDraft(userId, draft, null, number);
            }
            return understand(userId, draft, text);
        } catch (CreditToolException e) {
            return Reply.of(explain(e));
        } catch (RuntimeException e) {
            log.error("Échange Telegram interrompu", e);
            return Reply.of(UNAVAILABLE + "Réessayez plus tard.");
        }
    }

    /** Un bouton d'un ancien récapitulatif ne confirme jamais le récapitulatif actuel. */
    public Reply confirm(long userId, String confirmationId) {
        Draft draft = drafts.get(userId);
        if (draft == null || !confirmationId.equals(draft.confirmationId())) {
            return Reply.of("Ce récapitulatif n'est plus valable. Envoyez /credit pour recommencer.");
        }
        try {
            Credit credit = creditClient.submit(userId, draft.amount(), draft.durationMonths(), confirmationId);
            drafts.remove(userId);
            return Reply.of("Votre demande est enregistrée. Référence : " + credit.reference()
                    + "\nStatut : en attente. Suivez-la avec /demandes ou dans votre espace EBank.");
        } catch (CreditToolException e) {
            drafts.remove(userId);
            return Reply.of(explain(e));
        } catch (RuntimeException e) {
            log.error("Dépôt impossible depuis Telegram", e);
            // Le même identifiant est renvoyé au nouvel essai : la demande ne peut pas être créée deux fois
            return new Reply(UNAVAILABLE + "Votre brouillon est gardé : réessayez dans un instant.", confirmationId);
        }
    }

    public Reply cancel(long userId) {
        drafts.remove(userId);
        return Reply.of("C'est annulé, aucune demande n'a été déposée.");
    }

    private Reply start(long userId, String code) {
        if (code.isEmpty()) {
            return Reply.of("Bienvenue chez EBank.\n" + HELP);
        }
        drafts.remove(userId);
        String name = creditClient.link(code, userId);
        return Reply.of("Votre compte Telegram est associé au client " + name + ".\n" + HELP);
    }

    private Reply understand(long userId, Draft draft, String text) {
        CreditIntent intent = intentExtractor.extract(text);
        if (intent == null || intent.action() == null) {
            return Reply.of(HELP);
        }
        return switch (intent.action()) {
            case DEMANDE_CREDIT -> updateDraft(userId, draft, positive(intent.amount()), positive(intent.durationMonths()));
            case SUIVI -> track(userId);
            case AUTRE -> Reply.of(HELP);
        };
    }

    private Reply updateDraft(long userId, Draft current, BigDecimal amount, Integer durationMonths) {
        if (current == null) {
            // Vérifie l'association et la disponibilité du service avant de poser des questions au client
            creditClient.track(userId);
            current = Draft.EMPTY;
        }
        Draft draft = current.with(amount, durationMonths);
        drafts.put(userId, draft);
        if (draft.amount() == null) {
            return Reply.of("Quel montant souhaitez-vous emprunter ?");
        }
        if (draft.durationMonths() == null) {
            return Reply.of("Sur combien de mois ?");
        }
        return new Reply("""
                Récapitulatif de votre demande de crédit :
                Montant : %s
                Durée : %d mois

                Confirmez-vous le dépôt ? Rien n'est envoyé sans votre confirmation."""
                .formatted(draft.amount().toPlainString(), draft.durationMonths()), draft.confirmationId());
    }

    private Reply track(long userId) {
        List<Credit> credits = creditClient.track(userId);
        if (credits.isEmpty()) {
            return Reply.of("Vous n'avez aucune demande de crédit.");
        }
        StringBuilder text = new StringBuilder("Vos demandes de crédit :");
        for (Credit credit : credits) {
            text.append("\n• ").append(credit.reference()).append(" : ").append(credit.amount().toPlainString())
                    .append(" sur ").append(credit.durationMonths()).append(" mois, ").append(label(credit.status()));
            if (credit.decisionReason() != null) {
                text.append(" (").append(credit.decisionReason()).append(")");
            }
        }
        return Reply.of(text.toString());
    }

    private static String explain(CreditToolException e) {
        String message = String.valueOf(e.getMessage());
        return message.contains("n'est associé à aucun client")
                ? LINK_HELP
                // Retire le chemin technique des messages de validation, comme « submit.request.amount: »
                : message.replaceAll("[\\w.]+\\.\\w+: ", "");
    }

    private static String label(String status) {
        return switch (status) {
            case "ACCEPTEE" -> "acceptée";
            case "REFUSEE" -> "refusée";
            default -> "en attente";
        };
    }

    private static BigDecimal positive(BigDecimal value) {
        return value == null || value.signum() <= 0 ? null : value;
    }

    private static Integer positive(Integer value) {
        return value == null || value <= 0 ? null : value;
    }
}
