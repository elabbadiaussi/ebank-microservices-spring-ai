package ma.enset.ebankservice;

import ma.enset.ebankservice.dtos.BankAccountRequestDTO;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.service.BankAccountService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;

@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    /** Données de démonstration : un compte courant et un compte épargne pour les clients 1 à 3. */
    @Bean
    CommandLineRunner initAccounts(BankAccountService accountService) {
        return args -> {
            for (long customerId = 1; customerId <= 3; customerId++) {
                accountService.saveAccount(new BankAccountRequestDTO(
                        BigDecimal.valueOf(10000 * customerId), AccountType.CURRENT_ACCOUNT, customerId));
                accountService.saveAccount(new BankAccountRequestDTO(
                        BigDecimal.valueOf(25000 * customerId), AccountType.SAVING_ACCOUNT, customerId));
            }
        };
    }
}
