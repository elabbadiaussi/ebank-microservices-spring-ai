package ma.enset.creditservice.dtos;

/** averageDecisionSeconds est null tant qu'aucune demande de la période n'est traitée. */
public record CreditStatsDTO(long pending, long accepted, long refused, Double averageDecisionSeconds) {
}
