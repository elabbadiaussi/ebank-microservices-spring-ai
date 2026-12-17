package ma.enset.notificationservice.web;

import lombok.RequiredArgsConstructor;
import ma.enset.notificationservice.entities.Notification;
import ma.enset.notificationservice.repository.NotificationRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationRestController {
    private final NotificationRepository notificationRepository;

    /** Chaque client ne reçoit que ses propres notifications. */
    @GetMapping
    @PreAuthorize("hasRole('CLIENT')")
    public List<Notification> getMine(@AuthenticationPrincipal Jwt jwt) {
        return notificationRepository.findByClientIdOrderByCreatedAtDesc(jwt.getSubject());
    }
}
