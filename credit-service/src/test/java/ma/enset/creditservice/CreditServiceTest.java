package ma.enset.creditservice;

import com.jayway.jsonpath.JsonPath;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.events.OutboxPublisher;
import ma.enset.creditservice.exceptions.TelegramLinkException;
import ma.enset.creditservice.mcp.CreditMcpTools;
import ma.enset.creditservice.repository.CreditRequestRepository;
import ma.enset.creditservice.repository.OutboxEventRepository;
import ma.enset.creditservice.service.CreditService;
import ma.enset.creditservice.service.TelegramLinkService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false", "spring.datasource.url=jdbc:h2:mem:credit-test",
        "spring.kafka.admin.auto-create=false", "credit.outbox.delay=3600000"})
@AutoConfigureMockMvc
class CreditServiceTest {
    private static final JwtRequestPostProcessor MOHAMED = user("mohamed", "CLIENT");
    private static final JwtRequestPostProcessor IMANE = user("imane", "CLIENT");
    private static final JwtRequestPostProcessor ADVISOR = user("sara", "CONSEILLER");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private CreditService creditService;
    @Autowired
    private TelegramLinkService linkService;
    @Autowired
    private CreditMcpTools mcpTools;
    @Autowired
    private OutboxPublisher publisher;
    @Autowired
    private CreditRequestRepository creditRepository;
    @Autowired
    private OutboxEventRepository outboxRepository;
    @MockitoBean
    private KafkaTemplate<String, String> kafkaTemplate;

    @BeforeEach
    void cleanDatabase() {
        creditRepository.deleteAll();
        outboxRepository.deleteAll();
    }

    private static JwtRequestPostProcessor user(String name, String role) {
        return jwt().jwt(j -> j.subject(name + "-id").claim("preferred_username", name))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private String submitAsMohamed() throws Exception {
        String body = mvc.perform(json(post("/credits"), "{\"amount\":50000,\"durationMonths\":24}").with(MOHAMED))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("EN_ATTENTE"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.reference");
    }

    @Test
    void refusesARequestWithoutToken() throws Exception {
        mvc.perform(get("/credits/mine")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAnInvalidAmount() throws Exception {
        mvc.perform(json(post("/credits"), "{\"amount\":5,\"durationMonths\":24}").with(MOHAMED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @Test
    void aClientOnlySeesTheirOwnRequests() throws Exception {
        String reference = submitAsMohamed();
        mvc.perform(get("/credits/" + reference).with(MOHAMED)).andExpect(status().isOk());
        mvc.perform(get("/credits/" + reference).with(IMANE)).andExpect(status().isForbidden());
        mvc.perform(get("/credits/mine").with(IMANE)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void aClientCannotDecideNorSeeTheDashboard() throws Exception {
        String reference = submitAsMohamed();
        mvc.perform(get("/credits/stats").with(MOHAMED)).andExpect(status().isForbidden());
        mvc.perform(get("/credits").with(MOHAMED)).andExpect(status().isForbidden());
        mvc.perform(json(put("/credits/" + reference + "/decision"), "{\"accepted\":true,\"reason\":\"ok\"}").with(MOHAMED))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyTheBotReachesTheMcpServer() throws Exception {
        mvc.perform(json(post("/mcp"), "{}").with(MOHAMED)).andExpect(status().isForbidden());
        mvc.perform(json(post("/mcp"), "{}").with(ADVISOR)).andExpect(status().isForbidden());
    }

    @Test
    void aDecisionNeedsAReasonAndIsFinal() throws Exception {
        String url = "/credits/" + submitAsMohamed() + "/decision";
        mvc.perform(json(put(url), "{\"accepted\":false,\"reason\":\" \"}").with(ADVISOR))
                .andExpect(status().isBadRequest());
        mvc.perform(json(put(url), "{\"accepted\":false,\"reason\":\"Revenus insuffisants\"}").with(ADVISOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REFUSEE"));
        mvc.perform(json(put(url), "{\"accepted\":true,\"reason\":\"Finalement oui\"}").with(ADVISOR))
                .andExpect(status().isConflict());
        mvc.perform(get("/credits/stats").with(ADVISOR))
                .andExpect(jsonPath("$.pending").value(0))
                .andExpect(jsonPath("$.refused").value(1))
                .andExpect(jsonPath("$.averageDecisionSeconds").isNumber());
        mvc.perform(get("/credits/stats?to=2020-01-01").with(ADVISOR))
                .andExpect(jsonPath("$.refused").value(0));
    }

    @Test
    void telegramUsesTheLinkedIdentityAndNeverCreatesADuplicate() {
        BigDecimal amount = BigDecimal.valueOf(20000);
        assertThatThrownBy(() -> mcpTools.submit(42L, amount, 12, "c1")).isInstanceOf(TelegramLinkException.class);
        String code = linkService.createCode("mohamed-id", "mohamed").code();
        assertThat(mcpTools.link(code, 42L)).isEqualTo("mohamed");
        assertThatThrownBy(() -> mcpTools.link(code, 43L)).isInstanceOf(TelegramLinkException.class);

        String reference = mcpTools.submit(42L, amount, 12, "c1").reference();
        assertThat(mcpTools.submit(42L, amount, 12, "c1").reference()).isEqualTo(reference);
        assertThat(mcpTools.track(42L)).singleElement()
                .satisfies(c -> assertThat(c.channel()).isEqualTo(Channel.TELEGRAM));
    }

    @Test
    void keepsAnEventUntilKafkaAcceptsIt() {
        String reference = creditService.submit(new CreditRequestDTO(BigDecimal.valueOf(9000), 12),
                "mohamed-id", "mohamed", Channel.ANGULAR, null).getReference();
        when(kafkaTemplate.send(any(String.class), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("arrêté")))
                .thenReturn(CompletableFuture.completedFuture(null));
        publisher.publishPending();
        assertThat(outboxRepository.findTop50BySentAtIsNullOrderById()).hasSize(1);
        publisher.publishPending();
        publisher.publishPending();
        assertThat(outboxRepository.findTop50BySentAtIsNullOrderById()).isEmpty();
        verify(kafkaTemplate, times(2)).send(eq("credit-events"), eq(reference), contains("DEMANDE_CREEE"));
    }
}
