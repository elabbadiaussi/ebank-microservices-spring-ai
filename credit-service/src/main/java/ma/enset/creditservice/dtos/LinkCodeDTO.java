package ma.enset.creditservice.dtos;

import java.time.Instant;

public record LinkCodeDTO(String code, Instant expiresAt) {
}
