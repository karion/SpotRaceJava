package pl.net.karion.SpotRacer.user.exception;

public class CantChangeUserFromOtherCompanyException extends RuntimeException {
    public static final String CANT_CHANGE_USER_FROM_OTHER_COMPANY = "User can't change user from other company.";

    public CantChangeUserFromOtherCompanyException(String message) {
        super(message);
    }

    public CantChangeUserFromOtherCompanyException() {
        super(CANT_CHANGE_USER_FROM_OTHER_COMPANY);
    }
}
