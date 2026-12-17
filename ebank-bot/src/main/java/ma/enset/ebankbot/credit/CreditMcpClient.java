package ma.enset.ebankbot.credit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Client MCP de credit-service. Il est séparé des autres serveurs MCP : ses outils agissent au nom d'un client,
 * donc ils ne sont jamais proposés au modèle ni aux chats web et Discord.
 */
@Slf4j
@Component
public class CreditMcpClient {
    private final String url;
    private final BotTokenProvider tokenProvider;
    private final ObjectMapper objectMapper;
    private McpSyncClient client;

    public CreditMcpClient(@Value("${credit.mcp.url}") String url, BotTokenProvider tokenProvider,
                           ObjectMapper objectMapper) {
        this.url = url;
        this.tokenProvider = tokenProvider;
        this.objectMapper = objectMapper;
    }

    /** Retourne le nom du client associé. */
    public String link(String code, long telegramUserId) {
        return call("associerTelegram", Map.of("code", code, "telegramUserId", telegramUserId));
    }

    public Credit submit(long telegramUserId, BigDecimal amount, int durationMonths, String confirmationId) {
        return read(call("deposerDemandeCredit", Map.of("telegramUserId", telegramUserId, "amount", amount,
                "durationMonths", durationMonths, "confirmationId", confirmationId)), new TypeReference<>() {
        });
    }

    public List<Credit> track(long telegramUserId) {
        return read(call("suivreDemandesCredit", Map.of("telegramUserId", telegramUserId)), new TypeReference<>() {
        });
    }

    private synchronized String call(String tool, Map<String, Object> arguments) {
        CallToolRequest request = new CallToolRequest(tool, arguments);
        CallToolResult result;
        try {
            result = connected().callTool(request);
        } catch (RuntimeException e) {
            // La session est perdue quand credit-service redémarre : une seule reconnexion, sans risque de doublon
            log.warn("Appel MCP {} échoué, reconnexion à {} : {}", tool, url, e.getMessage());
            close();
            result = connected().callTool(request);
        }
        String text = result.content().stream()
                .filter(TextContent.class::isInstance)
                .map(content -> ((TextContent) content).text())
                .collect(Collectors.joining());
        if (Boolean.TRUE.equals(result.isError())) {
            throw new CreditToolException(text);
        }
        return text;
    }

    private McpSyncClient connected() {
        if (client == null) {
            var transport = HttpClientStreamableHttpTransport.builder(url)
                    .httpRequestCustomizer((request, method, endpoint, body, context) ->
                            request.header("Authorization", "Bearer " + tokenProvider.getToken()))
                    .build();
            McpSyncClient created = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(15)).build();
            created.initialize();
            client = created;
        }
        return client;
    }

    @PreDestroy
    synchronized void close() {
        if (client != null) {
            client.close();
            client = null;
        }
    }

    private <T> T read(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Réponse inattendue de credit-service", e);
        }
    }
}
