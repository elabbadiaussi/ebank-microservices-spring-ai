package ma.enset.ebankservice.exceptions;

public class BankAccountNotFoundException extends RuntimeException {
    public BankAccountNotFoundException(String id) {
        super("Compte introuvable : " + id);
    }
}
