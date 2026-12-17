package ma.enset.creditservice.service;

import lombok.RequiredArgsConstructor;
import ma.enset.creditservice.dtos.LinkCodeDTO;
import ma.enset.creditservice.entities.TelegramLink;
import ma.enset.creditservice.entities.TelegramLinkCode;
import ma.enset.creditservice.exceptions.TelegramLinkException;
import ma.enset.creditservice.repository.TelegramLinkCodeRepository;
import ma.enset.creditservice.repository.TelegramLinkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TelegramLinkService {
    private static final Duration VALIDITY = Duration.ofMinutes(10);
    /** Sans 0, O, 1 ni I, faciles à confondre. */
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TelegramLinkRepository linkRepository;
    private final TelegramLinkCodeRepository codeRepository;

    @Transactional
    public LinkCodeDTO createCode(String clientId, String clientName) {
        codeRepository.deleteByClientId(clientId);
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        Instant expiresAt = Instant.now().plus(VALIDITY);
        codeRepository.save(new TelegramLinkCode(code.toString(), clientId, clientName, expiresAt));
        return new LinkCodeDTO(code.toString(), expiresAt);
    }

    @Transactional
    public TelegramLink link(String code, Long telegramUserId) {
        TelegramLinkCode linkCode = codeRepository.findById(code.strip().toUpperCase())
                .filter(c -> c.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new TelegramLinkException("Code invalide ou expiré"));
        codeRepository.delete(linkCode);
        return linkRepository.save(new TelegramLink(
                telegramUserId, linkCode.getClientId(), linkCode.getClientName(), Instant.now()));
    }

    public TelegramLink getLink(Long telegramUserId) {
        return linkRepository.findById(telegramUserId)
                .orElseThrow(() -> new TelegramLinkException("Ce compte Telegram n'est associé à aucun client"));
    }

    public boolean isLinked(String clientId) {
        return linkRepository.existsByClientId(clientId);
    }
}
