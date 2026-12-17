package ma.enset.notificationservice.events;

/** Partie utile à ce service des événements publiés par credit-service. */
public record CreditEvent(String eventId, String type, String reference, String clientId,
                          String status, String decisionReason) {
}
