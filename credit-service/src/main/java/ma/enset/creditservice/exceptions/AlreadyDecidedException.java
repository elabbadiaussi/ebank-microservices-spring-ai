package ma.enset.creditservice.exceptions;

public class AlreadyDecidedException extends RuntimeException {
    public AlreadyDecidedException(String reference) {
        super("La demande " + reference + " est déjà traitée");
    }
}
