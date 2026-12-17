package ma.enset.ebankbot.credit;

import ma.enset.ebankbot.credit.CreditConversation.Reply;
import ma.enset.ebankbot.credit.CreditIntent.Action;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditConversationTest {
    private static final long USER = 42L;
    private static final Credit CREDIT = new Credit("CR-1", BigDecimal.valueOf(50000), 24, "EN_ATTENTE", null);

    @Mock
    private CreditIntentExtractor intentExtractor;
    @Mock
    private CreditMcpClient creditClient;
    @InjectMocks
    private CreditConversation conversation;

    private Reply reachSummary() {
        conversation.onMessage(USER, "/credit");
        conversation.onMessage(USER, "50 000");
        return conversation.onMessage(USER, "24");
    }

    private void verifyNothingSubmitted() {
        verify(creditClient, never()).submit(anyLong(), any(), anyInt(), any());
    }

    @Test
    void submitsOnlyAfterAnExplicitConfirmation() {
        Reply summary = reachSummary();
        assertThat(summary.text()).contains("50000", "24 mois");
        verifyNothingSubmitted();

        when(creditClient.submit(USER, BigDecimal.valueOf(50000), 24, summary.confirmationId())).thenReturn(CREDIT);
        assertThat(conversation.onMessage(USER, "Oui").text()).contains("CR-1");
        assertThat(conversation.confirm(USER, summary.confirmationId()).text()).contains("plus valable");
        verify(creditClient, times(1)).submit(anyLong(), any(), anyInt(), any());
    }

    @Test
    void anInterruptedOrCancelledExchangeCreatesNothing() {
        reachSummary();
        conversation.onMessage(USER, "annuler");
        when(intentExtractor.extract("oui")).thenReturn(new CreditIntent(Action.AUTRE, null, null));
        conversation.onMessage(USER, "oui");
        verifyNothingSubmitted();
    }

    @Test
    void understandsASentenceAndAsksOnlyForWhatIsMissing() {
        when(intentExtractor.extract("je veux 50000"))
                .thenReturn(new CreditIntent(Action.DEMANDE_CREDIT, BigDecimal.valueOf(50000), null));
        assertThat(conversation.onMessage(USER, "je veux 50000").text()).contains("combien de mois");
        assertThat(conversation.onMessage(USER, "24").confirmationId()).isNotNull();
    }

    @Test
    void anOldButtonCannotConfirmANewSummary() {
        Reply first = reachSummary();
        when(intentExtractor.extract("plutôt 60000"))
                .thenReturn(new CreditIntent(Action.DEMANDE_CREDIT, BigDecimal.valueOf(60000), null));
        Reply second = conversation.onMessage(USER, "plutôt 60000");
        assertThat(second.confirmationId()).isNotEqualTo(first.confirmationId());
        conversation.confirm(USER, first.confirmationId());
        verifyNothingSubmitted();
    }

    @Test
    void keepsTheSameConfirmationWhenTheServiceIsDown() {
        Reply summary = reachSummary();
        when(creditClient.submit(anyLong(), any(), anyInt(), eq(summary.confirmationId())))
                .thenThrow(new IllegalStateException("arrêté")).thenReturn(CREDIT);
        Reply failure = conversation.confirm(USER, summary.confirmationId());
        assertThat(failure.text()).contains("indisponible");
        assertThat(conversation.confirm(USER, failure.confirmationId()).text()).contains("CR-1");
    }

    @Test
    void anUnlinkedAccountIsInvitedToLinkFirst() {
        when(creditClient.track(USER))
                .thenThrow(new CreditToolException("Ce compte Telegram n'est associé à aucun client"));
        assertThat(conversation.onMessage(USER, "/credit").text()).contains("/start VOTRE_CODE");
    }

    @Test
    void showsTheStatusOfTheClientsRequests() {
        when(creditClient.track(USER)).thenReturn(List.of(CREDIT,
                new Credit("CR-2", BigDecimal.valueOf(9000), 12, "REFUSEE", "Revenus insuffisants")));
        assertThat(conversation.onMessage(USER, "/demandes").text())
                .contains("CR-1", "en attente", "CR-2", "refusée (Revenus insuffisants)");
    }
}
