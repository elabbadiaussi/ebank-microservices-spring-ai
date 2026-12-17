package ma.enset.creditservice.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;
import ma.enset.creditservice.dtos.CreditStatsDTO;
import ma.enset.creditservice.dtos.DecisionDTO;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.service.CreditService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credits")
@RequiredArgsConstructor
public class CreditRestController {
    private final CreditService creditService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditResponseDTO submit(@Valid @RequestBody CreditRequestDTO request, @AuthenticationPrincipal Jwt jwt) {
        return CreditResponseDTO.from(creditService.submit(
                request, jwt.getSubject(), jwt.getClaimAsString("preferred_username"), Channel.ANGULAR, null));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditResponseDTO> getMine(@AuthenticationPrincipal Jwt jwt) {
        return toDtos(creditService.getByClient(jwt.getSubject()));
    }

    /** Un client ne voit que ses demandes ; un conseiller les voit toutes. */
    @GetMapping("/{reference}")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public CreditResponseDTO getByReference(@PathVariable String reference, Authentication authentication) {
        CreditRequest credit = creditService.getByReference(reference);
        boolean advisor = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CONSEILLER"));
        if (!advisor && !credit.getClientId().equals(authentication.getName())) {
            throw new AccessDeniedException("Cette demande appartient à un autre client");
        }
        return CreditResponseDTO.from(credit);
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<CreditResponseDTO> getAll(@RequestParam(required = false) LocalDate from,
                                          @RequestParam(required = false) LocalDate to) {
        return toDtos(creditService.getByPeriod(from, to));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditStatsDTO getStats(@RequestParam(required = false) LocalDate from,
                                   @RequestParam(required = false) LocalDate to) {
        return creditService.getStats(from, to);
    }

    @PutMapping("/{reference}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditResponseDTO decide(@PathVariable String reference, @Valid @RequestBody DecisionDTO decision,
                                    @AuthenticationPrincipal Jwt jwt) {
        return CreditResponseDTO.from(
                creditService.decide(reference, decision, jwt.getClaimAsString("preferred_username")));
    }

    private static List<CreditResponseDTO> toDtos(List<CreditRequest> credits) {
        return credits.stream().map(CreditResponseDTO::from).toList();
    }
}
