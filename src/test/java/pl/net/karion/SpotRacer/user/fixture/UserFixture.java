package pl.net.karion.SpotRacer.user.fixture;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pl.net.karion.SpotRacer.company.fixture.CompanyFixture;
import pl.net.karion.SpotRacer.company.model.Company;
import pl.net.karion.SpotRacer.user.model.Role;
import pl.net.karion.SpotRacer.user.model.User;
import pl.net.karion.SpotRacer.user.model.UserRepository;

import java.util.UUID;

@Component
public class UserFixture {
    public final static String UNIVERSAL_PASSWORD = "password123";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CompanyFixture companyFixture;
    private Role Role;

    public UserFixture(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        CompanyFixture companyFixture
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.companyFixture = companyFixture;
    }

    public static String randomEmail() {
        return "tine.test-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    public User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "tine.test-" + suffix + "@example.com";
        return createUser(email, "Tina", "Testówna");
    }

    public User createUser(String email, String firstname, String lastname) {

        User user = new User(
                UUID.randomUUID(),
                email,
                passwordEncoder.encode(UNIVERSAL_PASSWORD),
                firstname,
                lastname,
                this.companyFixture.createCompany()
        );
        user.addRole(Role.USER);
        return userRepository.saveAndFlush(user);
    }

    public User createAdmin(String email) {
        User user = new User(
                UUID.randomUUID(),
                email,
                passwordEncoder.encode(UNIVERSAL_PASSWORD),
                "Ada",
                "Admin",
            null
        );
        user.addRole(Role.USER);
        user.addRole(Role.ADMIN);
        return userRepository.saveAndFlush(user);
    }

    public User createAdminOnlyRole(String email) {
        User user = new User(
                UUID.randomUUID(),
                email,
                passwordEncoder.encode(UNIVERSAL_PASSWORD),
                "Ada",
                "Admin",
            null
        );
        user.addRole(Role.ADMIN);
        return userRepository.saveAndFlush(user);
    }

    public User createCompanyAdmin(String email, Company company) {
        User user = new User(
            UUID.randomUUID(),
            email,
            passwordEncoder.encode(UNIVERSAL_PASSWORD),
            "Felicja",
            "Firmowa",
            company
        );
        user.addRole(Role.COMPANY_ADMIN);
        return userRepository.saveAndFlush(user);
    }

    public User createUserWithCompany(String email, Company company) {
        User user = new User(
            UUID.randomUUID(),
            email,
            passwordEncoder.encode(UNIVERSAL_PASSWORD),
            "Urszula",
            "Firmowa",
            company
        );
        user.addRole(Role.USER);
        return userRepository.saveAndFlush(user);
    }

    public User addRoleToUser(User user, Role role) {
        user.addRole(role);
        return userRepository.saveAndFlush(user);
    }
}