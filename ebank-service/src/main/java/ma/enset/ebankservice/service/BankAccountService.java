package ma.enset.ebankservice.service;

import lombok.RequiredArgsConstructor;
import ma.enset.ebankservice.clients.CustomerRestClient;
import ma.enset.ebankservice.dtos.BankAccountRequestDTO;
import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.exceptions.BankAccountNotFoundException;
import ma.enset.ebankservice.repository.BankAccountRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BankAccountService {
    private final BankAccountRepository accountRepository;
    private final CustomerRestClient customerRestClient;

    public List<BankAccount> getAllAccounts() {
        return accountRepository.findAll();
    }

    public List<BankAccount> getAccountsByCustomer(Long customerId) {
        return accountRepository.findByCustomerId(customerId);
    }

    /** Retourne le compte complété par les informations de son client (appel à customer-service). */
    public BankAccount getAccountById(String id) {
        BankAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new BankAccountNotFoundException(id));
        account.setCustomer(customerRestClient.getCustomerById(account.getCustomerId()));
        return account;
    }

    public BankAccount saveAccount(BankAccountRequestDTO request) {
        return accountRepository.save(BankAccount.builder()
                .id(UUID.randomUUID().toString())
                .createdAt(LocalDateTime.now())
                .balance(request.balance())
                .type(request.type())
                .customerId(request.customerId())
                .build());
    }
}
