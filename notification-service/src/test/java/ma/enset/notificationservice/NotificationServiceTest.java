package ma.enset.notificationservice;

import com.fasterxml.jackson.core.JsonProcessingException;
import ma.enset.notificationservice.events.CreditEventListener;
import ma.enset.notificationservice.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false", "spring.datasource.url=jdbc:h2:mem:notification-test",
        "spring.kafka.admin.auto-create=false", "spring.kafka.listener.auto-startup=false"})
@AutoConfigureMockMvc
class NotificationServiceTest {
    private static final String DECISION = """
            {"eventId":"e1","type":"DEMANDE_TRAITEE","occurredAt":"2026-12-17T10:00:00Z","reference":"CR-1",
             "clientId":"mohamed-id","channel":"TELEGRAM","amount":5000,"status":"REFUSEE",
             "decisionReason":"Revenus insuffisants"}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private CreditEventListener listener;
    @Autowired
    private NotificationRepository notificationRepository;

    @BeforeEach
    void cleanDatabase() {
        notificationRepository.deleteAll();
    }

    private static JwtRequestPostProcessor user(String name, String role) {
        return jwt().jwt(j -> j.subject(name + "-id")).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void theSameEventCreatesOnlyOneNotification() throws JsonProcessingException {
        listener.onEvent(DECISION);
        listener.onEvent(DECISION);
        assertThat(notificationRepository.count()).isEqualTo(1);
    }

    @Test
    void aNewRequestDoesNotCreateANotification() throws JsonProcessingException {
        listener.onEvent(DECISION.replace("DEMANDE_TRAITEE", "DEMANDE_CREEE"));
        assertThat(notificationRepository.count()).isZero();
    }

    @Test
    void aClientOnlySeesTheirOwnNotifications() throws Exception {
        listener.onEvent(DECISION);
        mvc.perform(get("/notifications").with(user("mohamed", "CLIENT")))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].message").value(containsString("refusée")));
        mvc.perform(get("/notifications").with(user("imane", "CLIENT")))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/notifications").with(user("sara", "CONSEILLER"))).andExpect(status().isForbidden());
        mvc.perform(get("/notifications")).andExpect(status().isUnauthorized());
    }
}
