package ma.enset.customerservice;

import ma.enset.customerservice.entities.Customer;
import ma.enset.customerservice.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    /** Données de démonstration : la base H2 est en mémoire, donc vide à chaque démarrage. */
    @Bean
    CommandLineRunner initCustomers(CustomerRepository customerRepository) {
        return args -> customerRepository.saveAll(List.of(
                Customer.builder().name("Mohamed").email("mohamed@gmail.com").build(),
                Customer.builder().name("Imane").email("imane@gmail.com").build(),
                Customer.builder().name("Yassine").email("yassine@gmail.com").build()
        ));
    }
}
