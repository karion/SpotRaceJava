package pl.net.karion.SpotRacer.user.exception;

public class CantSetCompanyAdminWithoutCompanyException extends RuntimeException {
    public static final String CANT_SET_COMPANY_ADMIN_WITHOUT_COMPANY = "Can't set Company_admin without company";

    public CantSetCompanyAdminWithoutCompanyException(String message) {
        super(message);
    }

    public CantSetCompanyAdminWithoutCompanyException() {
        super(CANT_SET_COMPANY_ADMIN_WITHOUT_COMPANY);
    }
}
