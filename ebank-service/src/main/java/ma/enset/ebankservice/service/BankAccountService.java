package ma.enset.ebankservice.service;

import lombok.RequiredArgsConstructor;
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

    public List<BankAccount> getAllAccounts() {
        return accountRepository.findAll();
    }

    public List<BankAccount> getAccountsByCustomer(Long customerId) {
        return accountRepository.findByCustomerId(customerId);
    }

    public BankAccount getAccountById(String id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new BankAccountNotFoundException(id));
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
