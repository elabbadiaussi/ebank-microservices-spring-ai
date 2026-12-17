package ma.enset.ebankservice.service;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.enset.ebankservice.clients.CustomerRestClient;
import ma.enset.ebankservice.dtos.BankAccountRequestDTO;
import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.exceptions.BankAccountNotFoundException;
import ma.enset.ebankservice.repository.BankAccountRepository;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class BankAccountService {
    private final BankAccountRepository accountRepository;
    private final CustomerRestClient customerRestClient;

    @McpTool(description = "Liste tous les comptes bancaires avec leur solde et leur type")
    public List<BankAccount> getAllAccounts() {
        return accountRepository.findAll();
    }

    @McpTool(description = "Liste les comptes bancaires d'un client")
    public List<BankAccount> getAccountsByCustomer(
            @McpToolParam(description = "Identifiant numérique du client") Long customerId) {
        return accountRepository.findByCustomerId(customerId);
    }

    /** Retourne le compte complété par les informations de son client (appel à customer-service). */
    @McpTool(description = "Retourne un compte bancaire et les informations de son client")
    public BankAccount getAccountById(@McpToolParam(description = "Identifiant du compte") String id) {
        BankAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new BankAccountNotFoundException(id));
        account.setCustomer(customerRestClient.getCustomerById(account.getCustomerId()));
        return account;
    }

    @McpTool(description = "Crée un compte bancaire pour un client existant")
    public BankAccount saveAccount(
            @McpToolParam(description = "Solde initial, type (CURRENT_ACCOUNT ou SAVING_ACCOUNT) et identifiant du client")
            @Valid BankAccountRequestDTO request) {
        return accountRepository.save(BankAccount.builder()
                .id(UUID.randomUUID().toString())
                .createdAt(LocalDateTime.now())
                .balance(request.balance())
                .type(request.type())
                .customerId(request.customerId())
                .build());
    }
}
