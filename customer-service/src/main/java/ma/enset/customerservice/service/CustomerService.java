package ma.enset.customerservice.service;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.enset.customerservice.dtos.CustomerRequestDTO;
import ma.enset.customerservice.entities.Customer;
import ma.enset.customerservice.exceptions.CustomerNotFoundException;
import ma.enset.customerservice.repository.CustomerRepository;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customerRepository;

    @McpTool(description = "Liste tous les clients de la banque")
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @McpTool(description = "Retourne un client à partir de son identifiant")
    public Customer getCustomerById(@McpToolParam(description = "Identifiant numérique du client") Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @McpTool(description = "Ajoute un nouveau client")
    public Customer saveCustomer(
            @McpToolParam(description = "Nom et email du client") @Valid CustomerRequestDTO request) {
        return customerRepository.save(Customer.builder()
                .name(request.name())
                .email(request.email())
                .build());
    }
}
