package ma.enset.customerservice.service;

import lombok.RequiredArgsConstructor;
import ma.enset.customerservice.dtos.CustomerRequestDTO;
import ma.enset.customerservice.entities.Customer;
import ma.enset.customerservice.exceptions.CustomerNotFoundException;
import ma.enset.customerservice.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customerRepository;

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    public Customer saveCustomer(CustomerRequestDTO request) {
        return customerRepository.save(Customer.builder()
                .name(request.name())
                .email(request.email())
                .build());
    }
}
