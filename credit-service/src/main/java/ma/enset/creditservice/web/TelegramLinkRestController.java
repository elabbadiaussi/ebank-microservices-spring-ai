package ma.enset.creditservice.web;

import lombok.RequiredArgsConstructor;
import ma.enset.creditservice.dtos.LinkCodeDTO;
import ma.enset.creditservice.service.TelegramLinkService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/telegram-link")
@PreAuthorize("hasRole('CLIENT')")
@RequiredArgsConstructor
public class TelegramLinkRestController {
    private final TelegramLinkService linkService;

    @GetMapping
    public Map<String, Boolean> getStatus(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("linked", linkService.isLinked(jwt.getSubject()));
    }

    @PostMapping("/code")
    public LinkCodeDTO createCode(@AuthenticationPrincipal Jwt jwt) {
        return linkService.createCode(jwt.getSubject(), jwt.getClaimAsString("preferred_username"));
    }
}
