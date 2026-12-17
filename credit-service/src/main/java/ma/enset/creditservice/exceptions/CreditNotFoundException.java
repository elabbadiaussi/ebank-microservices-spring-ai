package ma.enset.creditservice.exceptions;

public class CreditNotFoundException extends RuntimeException {
    public CreditNotFoundException(String reference) {
        super("Demande introuvable : " + reference);
    }
}
