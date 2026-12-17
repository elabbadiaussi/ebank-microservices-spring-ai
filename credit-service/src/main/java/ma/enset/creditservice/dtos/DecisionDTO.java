package ma.enset.creditservice.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DecisionDTO(@NotNull Boolean accepted, @NotBlank @Size(max = 255) String reason) {
}
