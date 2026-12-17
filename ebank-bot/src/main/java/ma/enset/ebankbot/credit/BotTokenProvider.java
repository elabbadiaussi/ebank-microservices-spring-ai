package ma.enset.ebankbot.credit;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;

/** Jeton Keycloak du compte technique ebank-bot (client credentials), renouvelé avant son expiration. */
@Component
public class BotTokenProvider {
    private final RestClient restClient = RestClient.create();
    private final String tokenUri;
    private final String clientSecret;
    private String token;
    private Instant renewAt = Instant.EPOCH;

    public BotTokenProvider(@Value("${credit.mcp.token-uri}") String tokenUri,
                            @Value("${credit.mcp.client-secret}") String clientSecret) {
        this.tokenUri = tokenUri;
        this.clientSecret = clientSecret;
    }

    public synchronized String getToken() {
        if (Instant.now().isAfter(renewAt)) {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", "ebank-bot");
            form.add("client_secret", clientSecret);
            TokenResponse response = restClient.post().uri(tokenUri).body(form).retrieve().body(TokenResponse.class);
            token = response.accessToken();
            renewAt = Instant.now().plusSeconds(response.expiresIn() - 30);
        }
        return token;
    }

    private record TokenResponse(@JsonProperty("access_token") String accessToken,
                                 @JsonProperty("expires_in") long expiresIn) {
    }
}
