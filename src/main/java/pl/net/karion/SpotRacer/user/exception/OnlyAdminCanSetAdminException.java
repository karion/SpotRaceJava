package pl.net.karion.SpotRacer.user.exception;

public class OnlyAdminCanSetAdminException extends RuntimeException {

    public static final String ONLY_ADMIN_CAN_SET_ADMIN_MESSAGE = "Only Admin can set Admin.";

    public OnlyAdminCanSetAdminException(String message) {
        super(message);
    }

    public OnlyAdminCanSetAdminException() {
        super(ONLY_ADMIN_CAN_SET_ADMIN_MESSAGE);
    }
}
