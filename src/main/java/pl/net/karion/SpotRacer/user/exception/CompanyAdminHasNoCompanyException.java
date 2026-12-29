package pl.net.karion.SpotRacer.user.exception;

public class CompanyAdminHasNoCompanyException extends RuntimeException {
    public static final String COMPANY_ADMIN_HAS_NO_COMPANY = "Company_Admin has no company";

    public CompanyAdminHasNoCompanyException(String message) {
        super(message);
    }

    public CompanyAdminHasNoCompanyException() {
        super(COMPANY_ADMIN_HAS_NO_COMPANY);
    }
}
