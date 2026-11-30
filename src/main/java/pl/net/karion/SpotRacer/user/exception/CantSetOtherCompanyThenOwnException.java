package pl.net.karion.SpotRacer.user.exception;

public class CantSetOtherCompanyThenOwnException extends RuntimeException {
    public static final String CANT_SET_OTHER_COMPANY_THEN_OWN = "User can't set other company then own.";

    public CantSetOtherCompanyThenOwnException(String message) {
        super(message);
    }

    public CantSetOtherCompanyThenOwnException() {
        super(CANT_SET_OTHER_COMPANY_THEN_OWN);
    }
}
