package ma.enset.ebankservice;

import ma.enset.ebankservice.clients.CustomerRestClient;
import ma.enset.ebankservice.model.Customer;
import ma.enset.ebankservice.service.BankAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class BankAccountRestControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private BankAccountService accountService;
    @MockitoBean
    private CustomerRestClient customerRestClient;

    @Test
    void returnsAnAccountWithItsCustomer() throws Exception {
        when(customerRestClient.getCustomerById(1L)).thenReturn(new Customer(1L, "Mohamed", "mohamed@gmail.com"));
        String id = accountService.getAccountsByCustomer(1L).getFirst().getId();
        mvc.perform(get("/accounts/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.name").value("Mohamed"));
    }

    @Test
    void returns404ForAnUnknownAccount() throws Exception {
        mvc.perform(get("/accounts/inconnu")).andExpect(status().isNotFound());
    }

    @Test
    void createsAnAccount() throws Exception {
        mvc.perform(post("/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"balance\":500,\"type\":\"SAVING_ACCOUNT\",\"customerId\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty());
    }

    @Test
    void rejectsANegativeBalance() throws Exception {
        mvc.perform(post("/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"balance\":-1,\"type\":\"SAVING_ACCOUNT\",\"customerId\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.balance").exists());
    }
}
