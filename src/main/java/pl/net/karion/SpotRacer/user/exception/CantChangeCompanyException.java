package pl.net.karion.SpotRacer.user.exception;

public class CantChangeCompanyException extends RuntimeException {
    public static final String CANT_CHANGE_COMPANY = "Can't change Company on user.";
    public CantChangeCompanyException(String message) {
        super(message);
    }

    public CantChangeCompanyException() {
        super(CANT_CHANGE_COMPANY);
    }
}
