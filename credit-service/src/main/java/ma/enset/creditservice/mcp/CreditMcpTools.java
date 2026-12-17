package ma.enset.creditservice.mcp;

import lombok.RequiredArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;
import ma.enset.creditservice.entities.TelegramLink;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.service.CreditService;
import ma.enset.creditservice.service.TelegramLinkService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Outils du chatbot Telegram. Seul le compte technique du bot (rôle BOT) atteint ce serveur MCP :
 * il garantit que telegramUserId vient de Telegram, et le client est retrouvé grâce à l'association.
 */
@Component
@RequiredArgsConstructor
public class CreditMcpTools {
    private static final String TELEGRAM_ID = "Identifiant Telegram de l'expéditeur du message";

    private final CreditService creditService;
    private final TelegramLinkService linkService;

    @McpTool(name = "associerTelegram", description = "Associe un compte Telegram au client qui a créé le code dans son espace EBank. Retourne le nom du client")
    public String link(@McpToolParam(description = "Code à usage unique") String code,
                       @McpToolParam(description = TELEGRAM_ID) Long telegramUserId) {
        return linkService.link(code, telegramUserId).getClientName();
    }

    @McpTool(name = "deposerDemandeCredit", description = "Dépose une demande de crédit que le client a explicitement confirmée. Retourne la demande avec sa référence")
    public CreditResponseDTO submit(@McpToolParam(description = TELEGRAM_ID) Long telegramUserId,
                                    @McpToolParam(description = "Montant du crédit") BigDecimal amount,
                                    @McpToolParam(description = "Durée en mois") Integer durationMonths,
                                    @McpToolParam(description = "Identifiant unique de la confirmation") String confirmationId) {
        TelegramLink client = linkService.getLink(telegramUserId);
        return CreditResponseDTO.from(creditService.submit(new CreditRequestDTO(amount, durationMonths),
                client.getClientId(), client.getClientName(), Channel.TELEGRAM, confirmationId));
    }

    @McpTool(name = "suivreDemandesCredit", description = "Liste les demandes de crédit du client associé à ce compte Telegram, avec leur statut")
    public List<CreditResponseDTO> track(@McpToolParam(description = TELEGRAM_ID) Long telegramUserId) {
        return creditService.getByClient(linkService.getLink(telegramUserId).getClientId())
                .stream().map(CreditResponseDTO::from).toList();
    }
}
