package pl.net.karion.SpotRacer.user.api;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import pl.net.karion.SpotRacer.company.fixture.CompanyFixture;
import pl.net.karion.SpotRacer.company.model.Company;
import pl.net.karion.SpotRacer.support.IntegrationTest;
import pl.net.karion.SpotRacer.user.exception.CantSetCompanyAdminWithoutCompanyException;
import pl.net.karion.SpotRacer.user.fixture.UserFixture;
import pl.net.karion.SpotRacer.user.model.Role;
import pl.net.karion.SpotRacer.user.model.User;

import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.hasSize;

public class RoleControllerTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserFixture userFixture;

    @Autowired
    private CompanyFixture companyFixture;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldAddRole() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdmin("admin-roleadd-api-" + suffix + "@example.com");
        String email = "roleadd-api-" + suffix + "@example.com";

        User saved = userFixture.createUser(email, "Renata", "Rolowa");

        String body = """
                {
                    "roles": [
                        "ADMIN"
                    ]
                }
            """;

        mockMvc
            .perform(post("/api/user/{id}/role", saved.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(saved.getId().toString()))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value("Renata"))
            .andExpect(jsonPath("$.lastname").value("Rolowa"))
            .andExpect(jsonPath("$.roles", hasSize(2)))
            .andExpect(jsonPath("$.roles", containsInAnyOrder("USER", "ADMIN")))
        ;
    }

    @Test
    void shouldNotAddSameRole() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdmin("admin-roleadd-api-" + suffix + "@example.com");
        String email = "roleadd-api-" + suffix + "@example.com";

        User saved = userFixture.createUser(email, "Renata", "Rolowa");

        String body = """
                {
                    "roles": [
                        "USER"
                    ]
                }
            """;

        mockMvc
            .perform(post("/api/user/{id}/role", saved.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(saved.getId().toString()))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value("Renata"))
            .andExpect(jsonPath("$.lastname").value("Rolowa"))
            .andExpect(jsonPath("$.roles", hasSize(1)))
            .andExpect(jsonPath("$.roles", containsInAnyOrder("USER")))
        ;
    }

    @Test
    void shouldFailAddingRoleBecauseOfAuthorization() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-api-" + suffix + "@example.com";

        User saved = userFixture.createUser(email, "Renata", "Rolowa");

        String body = """
                {
                    "roles": [
                        "ADMIN"
                    ]
                }
            """;

        mockMvc.perform(post("/api/user/{id}/role", saved.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(user("user").roles("USER")))
            .andExpect(status().isForbidden())
        ;
    }

    @Test
    void shouldDeleteRoles() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdmin("admin-roledelete-api-" + suffix + "@example.com");
        String email = "roleadd-api-" + suffix + "@example.com";

        User saved = this.userFixture.createAdmin(email);

        String body = """
                {
                    "roles": [
                        "ADMIN"
                    ]
                }
            """;

        mockMvc
            .perform(
                delete("/api/user/{id}/role", saved.getId())
                    .contentType(APPLICATION_JSON)
                    .content(body)
                    .with(jwt()
                        .jwt(builder -> builder.subject(admin.getId().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                    )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(saved.getId().toString()))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value("Ada"))
            .andExpect(jsonPath("$.lastname").value("Admin"))
            .andExpect(jsonPath("$.roles", hasSize(1)))
            .andExpect(jsonPath("$.roles", containsInAnyOrder("USER")))
        ;
    }

    @Test
    void shouldNotDeleteLastRoles() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdmin("admin-roledelete-api-" + suffix + "@example.com");
        String email = "roleadd-api-" + suffix + "@example.com";

        User saved = userFixture.createUser(email, "Renata", "Rolowa");

        String body = """
                {
                    "roles": [
                        "USER"
                    ]
                }
            """;

        mockMvc
            .perform(delete("/api/user/{id}/role", saved.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
            )
            .andExpect(status().isBadRequest())
        ;
    }


    @Test
    void shouldFailDeletingRoleBecauseOfAuthorization() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-api-" + suffix + "@example.com";

        User saved = userFixture.createUser(email, "Renata", "Rolowa");

        String body = """
                {
                    "roles": [
                        "ADMIN"
                    ]
                }
            """;

        mockMvc.perform(delete("/api/user/{id}/role", saved.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(user("user").roles("USER")))
            .andExpect(status().isForbidden())
        ;
    }

    @Test
    void shouldFailAddingRolesToNotExistingUser() throws Exception {

        UUID id = UUID.randomUUID();

        String body = """
                {
                    "roles": [
                        "ADMIN"
                    ]
                }
            """;

        mockMvc.perform(post("/api/user/{id}/role", id)
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isNotFound())
        ;
    }

    @Test
    void shouldFailDeletingRolesToNotExistingUser() throws Exception {

        UUID id = UUID.randomUUID();

        String body = """
                {
                    "roles": [
                        "ADMIN"
                    ]
                }
            """;

        mockMvc.perform(delete("/api/user/{id}/role", id)
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isNotFound())
        ;
    }

    // company admin nadane company_adminzmienia role
    @Test
    void shouldCompanyAdminAddCompanyAdminToCompanyUser() throws Exception {
        Company company = this.companyFixture.createCompany();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-api-" + suffix + "@example.com";

        User companyAdmin = this.userFixture.createCompanyAdmin(
            "company_admin_" + suffix + "@example.com",
            company
        );

        User user = this.userFixture.createUserWithCompany(email, company);

        String body = """
                {
                    "roles": ["COMPANY_ADMIN"]
            }
            """;

        mockMvc
            .perform(post("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(user.getId().toString()))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value(user.getFirstname()))
            .andExpect(jsonPath("$.lastname").value(user.getLastname()))
            .andExpect(jsonPath("$.roles", hasSize(2)))
            .andExpect(jsonPath("$.roles", containsInAnyOrder("USER", "COMPANY_ADMIN")))
        ;
    }

    @Test
    void shouldCompanyAdminBadRequestWhenDeleteWithEmptyRoleList() throws Exception {
        Company company = this.companyFixture.createCompany();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-api-" + suffix + "@example.com";

        User companyAdmin = this.userFixture.createCompanyAdmin(
            "company_admin_" + suffix + "@example.com",
            company
        );

        User user = this.userFixture.createUserWithCompany(email, company);

        String body = """
                {
                    "roles": []
                }
            """;

        mockMvc
            .perform(delete("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isBadRequest())
        ;
    }

    @Test
    void shouldCompanyAdminRemoveCompanyAdminRole() throws Exception {
        Company company = this.companyFixture.createCompany();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-api-" + suffix + "@example.com";

        User companyAdmin = this.userFixture.createCompanyAdmin(
            "company_admin_" + suffix + "@example.com",
            company
        );

        User user = this.userFixture.addRoleToUser(
            this.userFixture.createCompanyAdmin(email, company),
            Role.USER
        );

        String body = "{\"roles\": [\"COMPANY_ADMIN\"]}";

        mockMvc
            .perform(delete("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(user.getId().toString()))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value(user.getFirstname()))
            .andExpect(jsonPath("$.lastname").value(user.getLastname()))
            .andExpect(jsonPath("$.roles", hasSize(1)))
            .andExpect(jsonPath("$.roles", containsInAnyOrder("USER")))
        ;
    }

    @Test
    void shouldNotCompanyAdminRemoveAdminRole() throws Exception {
        Company company = this.companyFixture.createCompany();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-api-" + suffix + "@example.com";

        User companyAdmin = this.userFixture.createCompanyAdmin(
            "company_admin_" + suffix + "@example.com",
            company
        );

        User user = this.userFixture.addRoleToUser(
            this.userFixture.createCompanyAdmin(email, company),
            Role.ADMIN
        );

        String body = "{\"roles\": [\"ADMIN\"]}";

        mockMvc
            .perform(delete("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isForbidden())
        ;
    }

    @Test
    void shouldThrowUserNotFoundIfSendCorruptedUser() throws Exception {
        Company company = this.companyFixture.createCompany();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-api-" + suffix + "@example.com";

        User user = this.userFixture.createCompanyAdmin(email, company);

        String body = "{\"roles\": [\"COMPANY_ADMIN\"]}";

        mockMvc
            .perform(delete("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(UUID.randomUUID().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Logged user is incorrect"));
        ;
    }

    @Test
    void shouldThrowInternalServerErrorIfLoggedUserIsCOmpanyAdminWithoutCompany() throws Exception {
        Company company = this.companyFixture.createCompany();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-api-" + suffix + "@example.com";

        User companyAdminWithoutCompany = this.userFixture.createCompanyAdmin(
            "company_admin_" + suffix + "@example.com",
            this.companyFixture.createCompany()
        );

        int affectedRows = jdbcTemplate.update(
            "UPDATE sp_user SET company_id = NULL WHERE id = ?",
            companyAdminWithoutCompany.getId()
        );

        Assertions.assertEquals(1, affectedRows);
        User user = this.userFixture.createUserWithCompany(email, company);

        String body = """
                {
                    "roles": ["COMPANY_ADMIN"]
            }
            """;

        mockMvc
            .perform(post("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdminWithoutCompany.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isInternalServerError())
        ;
    }

    @Test
    void shouldFailOnAddRoleByCompanyAdminToOtherCompany() throws Exception {
        Company company = this.companyFixture.createCompany();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-other-company-api-" + suffix + "@example.com";

        Company otherCompany = this.companyFixture.createCompany();
        User companyAdmin = this.userFixture.createCompanyAdmin(
            "company_admin_other-company" + suffix + "@example.com",
            otherCompany
        );

        User user = this.userFixture.createUserWithCompany(email, company);

        String body = """
                {
                    "roles": ["COMPANY_ADMIN"]
            }
            """;

        mockMvc
            .perform(post("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isForbidden())
        ;

        mockMvc
            .perform(delete("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isForbidden())
        ;

        User userWithoutCompany = this.userFixture.createUserWithCompany(
            "roleadd-other-company-api-2" + suffix + "@example.com",
            null
        );

        mockMvc
            .perform(post("/api/user/{id}/role", userWithoutCompany.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isForbidden())
        ;

        mockMvc
            .perform(delete("/api/user/{id}/role", userWithoutCompany.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isForbidden())
        ;
    }

    @Test
    void shouldThrowForbiddenWhenCompanyAdminTryEditAdmin() throws Exception {
        Company company = this.companyFixture.createCompany();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "roleadd-other-company-api-" + suffix + "@example.com";

        User companyAdmin = this.userFixture.createCompanyAdmin(
            "company_admin_other-company" + suffix + "@example.com",
            company
        );

        User adminUser = this.userFixture.createUserWithCompany(
            "olny_admin_user" + suffix + "@example.com",
            company
        );

        String body = """
                {
                    "roles": ["ADMIN"]
            }
            """;
        mockMvc
            .perform(post("/api/user/{id}/role", adminUser.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(companyAdmin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isForbidden())
        ;
    }

    @Test
    void shouldThrowConflictWhenAddingCompanyAdminToUserWithoutCompany() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        User admin = this.userFixture.createAdminOnlyRole(
            "admin-" + suffix + "@example.com"
        );

        User user = this.userFixture.createUserWithCompany(
            "user-" + suffix + "@example.com",
            null
        );

        String body = """
                {
                    "roles": ["COMPANY_ADMIN"]
            }
            """;

        mockMvc
            .perform(post("/api/user/{id}/role", user.getId())
                .contentType(APPLICATION_JSON)
                .content(body)
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message")
                .value(CantSetCompanyAdminWithoutCompanyException.CANT_SET_COMPANY_ADMIN_WITHOUT_COMPANY))
        ;

    }
}
