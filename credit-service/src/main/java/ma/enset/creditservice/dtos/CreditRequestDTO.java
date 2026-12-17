package ma.enset.creditservice.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreditRequestDTO(
        @NotNull @Min(value = 1000, message = "le montant minimum est de 1000")
        @Max(value = 1_000_000, message = "le montant maximum est de 1000000") BigDecimal amount,
        @NotNull @Min(value = 6, message = "la durée minimum est de 6 mois")
        @Max(value = 300, message = "la durée maximum est de 300 mois") Integer durationMonths) {
}
