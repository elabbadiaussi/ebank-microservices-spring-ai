package ma.enset.customerservice.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequestDTO(
        @NotBlank @Size(min = 2, max = 50) String name,
        @NotBlank @Email String email) {
}
