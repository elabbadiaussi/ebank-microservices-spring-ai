package ma.enset.ebankbot.credit;

/** Refus expliqué par credit-service, dont le message peut être montré au client. */
public class CreditToolException extends RuntimeException {
    public CreditToolException(String message) {
        super(message);
    }
}
