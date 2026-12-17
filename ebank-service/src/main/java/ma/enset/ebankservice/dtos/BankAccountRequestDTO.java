package ma.enset.ebankservice.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import ma.enset.ebankservice.enums.AccountType;

import java.math.BigDecimal;

public record BankAccountRequestDTO(
        @NotNull @PositiveOrZero BigDecimal balance,
        @NotNull AccountType type,
        @NotNull Long customerId) {
}
