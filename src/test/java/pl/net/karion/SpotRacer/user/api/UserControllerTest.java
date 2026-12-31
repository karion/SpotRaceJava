package pl.net.karion.SpotRacer.user.api;

import org.aopalliance.intercept.MethodInterceptor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.Advised;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pl.net.karion.SpotRacer.company.fixture.CompanyFixture;
import pl.net.karion.SpotRacer.company.model.Company;
import pl.net.karion.SpotRacer.support.IntegrationTest;
import pl.net.karion.SpotRacer.user.exception.CantChangeCompanyException;
import pl.net.karion.SpotRacer.user.exception.CantSetOtherCompanyThenOwnException;
import pl.net.karion.SpotRacer.user.exception.CompanyAdminHasNoCompanyException;
import pl.net.karion.SpotRacer.user.exception.UserNotFoundException;
import pl.net.karion.SpotRacer.user.fixture.UserFixture;
import pl.net.karion.SpotRacer.user.model.Role;
import pl.net.karion.SpotRacer.user.model.User;
import pl.net.karion.SpotRacer.user.model.UserRepository;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
    import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

    class UserControllerTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserFixture userFixture;

    @Autowired
    private CompanyFixture companyFixture;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCreateUser() throws Exception {

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-%s@example.com".formatted(suffix));

        String email = "john-api-" + suffix + "@example.com";
        String body = """
                {
                  "email": "%s",
                  "password": "secret123",
                  "firstname": "John",
                  "lastname": "Doe",
                  "companyId": null
                }
                """.formatted(email);

        mockMvc.perform(post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(APPLICATION_JSON)
                .content(body)
            )

            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value("John"))
            .andExpect(jsonPath("$.lastname").value("Doe"))
        ;
    }

    @Test
    void shouldCreateUserWithCompany() throws Exception {

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-%s@example.com".formatted(suffix));

        Company company = this.companyFixture.createCompany();
        String email = "john-api-" + suffix + "@example.com";
        String body = """
                {
                  "email": "%s",
                  "password": "secret123",
                  "firstname": "John",
                  "lastname": "Doe",
                  "companyId": "%s"
                }
                """.formatted(email, company.getId().toString());

        mockMvc.perform(post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(APPLICATION_JSON)
                .content(body)
            )

            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value("John"))
            .andExpect(jsonPath("$.lastname").value("Doe"))
            .andExpect(jsonPath("$.companyId").value(company.getId().toString()))
            .andExpect(jsonPath("$.companyName").value(company.getName()))
        ;
    }

    @Test
    void shouldGetUserByIdAsAdmin() throws Exception {

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "pp-api-" + suffix + "@example.com";

        User saved = this.userFixture.createUser(email, "Paulina", "Pobrana");

        User admin = this.userFixture.createAdminOnlyRole("admin-" + suffix + "@example.com");

        mockMvc.perform(get("/api/user/{id}", saved.getId())
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(saved.getId().toString()))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value("Paulina"))
            .andExpect(jsonPath("$.lastname").value("Pobrana"))
        ;
    }

    @Test
    void shouldNotGetUserByRandomUuid() throws Exception {

        UUID id =  UUID.randomUUID();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-" + suffix + "@example.com");

        mockMvc.perform(get("/api/user/{id}", id.toString())
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
            )
            .andExpect(status().isNotFound())
        ;
    }

    @Test
    void shouldFailAuthorisation() throws Exception {
        UUID id =  UUID.randomUUID();

        mockMvc.perform(get("/api/user/{id}", id.toString())
                        .with(user("user").roles("USER")))
                .andExpect(status().isForbidden())
        ;
    }

    @Test
    void shouldFailWhenCreateWithSameEmail() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-%s@example.com".formatted(suffix));

        String email = "pp-api-" + suffix + "@example.com";

        User saved = userFixture.createUser(email, "Paulina", "Pobrana");

        String body = """
                {
                  "email": "%s",
                  "password": "secret123",
                  "firstname": "John",
                  "lastname": "Doe"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isConflict())
        ;
    }

    @Test
    void shouldBlockCompanyAdminCreatingWithoutCompany() throws Exception {
        Company company = this.companyFixture.createCompany();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createCompanyAdmin("admin-%s@example.com".formatted(suffix), company);

        String email = "pp-api-" + suffix + "@example.com";
        String body = """
            {
              "email": "%s",
              "password": "secret123",
              "firstname": "John",
              "lastname": "Doe",
              "companyId": null
            }
            """.formatted(email);

        mockMvc.perform(post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value(CantSetOtherCompanyThenOwnException.CANT_SET_OTHER_COMPANY_THEN_OWN))
        ;
    }

    @Test
    void shouldBlockCompanyAdminCreatingWithOtherCompany() throws Exception {
        Company adminCompany = this.companyFixture.createCompany();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createCompanyAdmin("admin-%s@example.com".formatted(suffix), adminCompany);

        Company userCompany = this.companyFixture.createCompany();
        String email = "pp-api-" + suffix + "@example.com";
        String body = """
            {
              "email": "%s",
              "password": "secret123",
              "firstname": "John",
              "lastname": "Doe",
              "companyId": "%s"
            }
            """.formatted(email, userCompany.getId().toString());

        mockMvc.perform(post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value(CantSetOtherCompanyThenOwnException.CANT_SET_OTHER_COMPANY_THEN_OWN))
        ;
    }

    @Test
    void shouldCompanyAdminCreateUser() throws Exception {
        Company company = this.companyFixture.createCompany();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createCompanyAdmin("admin-%s@example.com".formatted(suffix), company);

        String email = "pp-api-" + suffix + "@example.com";
        String body = """
            {
              "email": "%s",
              "password": "secret123",
              "firstname": "John",
              "lastname": "Doe",
              "companyId": "%s"
            }
            """.formatted(email, company.getId().toString());

        mockMvc.perform(post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value("John"))
            .andExpect(jsonPath("$.lastname").value("Doe"))
            .andExpect(jsonPath("$.companyId").value(company.getId().toString()))
            .andExpect(jsonPath("$.companyName").value(company.getName()))
        ;
    }

    @Test
    void shouldFailOnIncorrectData() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "pp-api-" + suffix + "@example.com";

        String body = """
                {
                  "email": "%s",
                  "firstname": "John",
                  "lastname": "Doe"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/user")
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
        ;
    }

    @Test
    void shouldFindUserWithSearch() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "pp-api-" + suffix + "@example.com";

        User saved = userFixture.createUser(email, "Sara", "Szukana");

        User admin = this.userFixture.createAdminOnlyRole("admin-" + suffix + "@example.com");

        mockMvc
            .perform(
                get("/api/user?search=szukana")
                .contentType(APPLICATION_JSON)
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.content.length()", greaterThanOrEqualTo(1)))
        ;
    }

    @Test
    void shouldBlockOnRequestWithConflict() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-%s@example.com".formatted(suffix));
        String email = "john-api-" + suffix + "@example.com";
        String body1 = """
            {
              "email": "%s",
              "password": "secret123",
              "firstname": "John",
              "lastname": "Doe",
              "companyId": null
            }
        """.formatted(email);

        String body2 = """
            {
              "email": "%s",
              "password": "secret123",
              "firstname": "Other",
              "lastname": "User",
              "companyId": null
            }
        """.formatted(email);


        Callable<MvcResult> requestA = () -> {
            return mockMvc.perform(
                post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body1)
            )
            .andReturn()
            ;
        };

        Callable<MvcResult> requestB = () -> {
            return mockMvc.perform(
                post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body2)
            )
            .andReturn()
            ;
        };

        CyclicBarrier barrier = new CyclicBarrier(2);

        MethodInterceptor interceptor = invocation -> {
            boolean matchingCall =
                invocation.getMethod().getName().equals("existsByEmail")
                    && invocation.getArguments().length == 1;

            // Wykonanie oryginalnej metody repozytorium.
            Object result = invocation.proceed();

            if (matchingCall) {
                barrier.await(5, TimeUnit.SECONDS);
            }

            return result;
        };

        Advised repositoryProxy = (Advised) userRepository;
        repositoryProxy.addAdvice(0, interceptor);

        try (var executor = Executors.newFixedThreadPool(2)) {
            Future<MvcResult> futureA = executor.submit(requestA);
            Future<MvcResult> futureB = executor.submit(requestB);

            try {
                MvcResult resultA = futureA.get(10, TimeUnit.SECONDS);
                MvcResult resultB = futureB.get(10, TimeUnit.SECONDS);

                List<MockHttpServletResponse> responses = List.of(
                    resultA.getResponse(),
                    resultB.getResponse()
                );

                User user = this.userRepository.findByEmail(email).orElse(null);
                assertThat(user).isNotNull();
                assertThat(responses.stream().map(MockHttpServletResponse::getStatus))
                    .containsExactlyInAnyOrder(409, 201);
                UUID userIdInDb = user.getId();

                if (resultA.getResponse().getStatus() == 201) {
                    jsonPath("$.id")
                        .value(user.getId().toString())
                        .match(resultA);
                } else if (resultB.getResponse().getStatus() == 201) {
                    jsonPath("$.id")
                        .value(user.getId().toString())
                        .match(resultB);
                }
            } finally {
                futureA.cancel(true);
                futureB.cancel(true);
            }
        } finally {
            repositoryProxy.removeAdvice(interceptor);
        }
    }

    @Test
    void shouldUpdateCompanyData() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-" + suffix + "@example.com");

        String email = "pp-api-" + suffix + "@example.com";

        Company currentCompany = this.companyFixture.createCompany();
        User user = this.userFixture.createUserWithCompany(email, currentCompany);

        String body = """
            {
              "firstname": "John",
              "lastname": "Doe",
              "companyId": "%s"
            }
            """.formatted(currentCompany.getId().toString());

        mockMvc.perform(put("/api/user/%s".formatted(user.getId().toString()))
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value("John"))
            .andExpect(jsonPath("$.lastname").value("Doe"))
            .andExpect(jsonPath("$.companyId").value(currentCompany.getId().toString()))
            .andExpect(jsonPath("$.companyName").value(currentCompany.getName()))
        ;
    }

        @Test
        void shouldUpdateUserByCompanyAdmin() throws Exception {
            String suffix = UUID.randomUUID().toString().substring(0, 8);

            String email = "pp-api-" + suffix + "@example.com";

            Company currentCompany = this.companyFixture.createCompany();
            User admin = this.userFixture.createCompanyAdmin("admin-" + suffix + "@example.com", currentCompany);
            User user = this.userFixture.createUserWithCompany(email, currentCompany);

            String body = """
            {
              "firstname": "John",
              "lastname": "Doe",
              "companyId": "%s"
            }
            """.formatted(currentCompany.getId().toString());

            mockMvc.perform(put("/api/user/%s".formatted(user.getId().toString()))
                    .with(jwt()
                        .jwt(builder -> builder.subject(admin.getId().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                    )
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.firstname").value("John"))
                .andExpect(jsonPath("$.lastname").value("Doe"))
                .andExpect(jsonPath("$.companyId").value(currentCompany.getId().toString()))
                .andExpect(jsonPath("$.companyName").value(currentCompany.getName()))
            ;
        }

    @Test
    void shouldBlockUnsettingCompanyByAdmin() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-" + suffix + "@example.com");

        String email = "pp-api-" + suffix + "@example.com";

        Company currentCompany = this.companyFixture.createCompany();
        User user = this.userFixture.createUserWithCompany(email, currentCompany);

        String body = """
            {
              "firstname": "John",
              "lastname": "Doe",
              "companyId": null
            }
            """;

        mockMvc.perform(put("/api/user/%s".formatted(user.getId().toString()))
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(CantChangeCompanyException.CANT_CHANGE_COMPANY))
        ;
    }
    @Test
    void shouldBlockUnsettingCompanyByCompanyAdmin() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        String email = "pp-api-" + suffix + "@example.com";

        Company currentCompany = this.companyFixture.createCompany();
        User admin = this.userFixture.createCompanyAdmin("admin-" + suffix + "@example.com", currentCompany);
        User user = this.userFixture.createUserWithCompany(email, currentCompany);

        String body = """
            {
              "firstname": "John",
              "lastname": "Doe",
              "companyId": null
            }
            """;

        mockMvc.perform(put("/api/user/%s".formatted(user.getId().toString()))
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(CantChangeCompanyException.CANT_CHANGE_COMPANY))
        ;
    }

    @Test
    void shouldBlockChangingCompanyByAdmin() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-" + suffix + "@example.com");

        String email = "pp-api-" + suffix + "@example.com";

        Company currentCompany = this.companyFixture.createCompany();
        Company otherCompany = this.companyFixture.createCompany();
        User user = this.userFixture.createUserWithCompany(email, currentCompany);

        String body = """
            {
              "firstname": "John",
              "lastname": "Doe",
              "companyId": "%s"
            }
            """.formatted(otherCompany.getId().toString());

        mockMvc.perform(put("/api/user/%s".formatted(user.getId().toString()))
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isBadRequest())
        ;
    }

    @Test
    void shouldBlockChangingCompanyByCompanyAdmin() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        String email = "pp-api-" + suffix + "@example.com";

        Company currentCompany = this.companyFixture.createCompany();
        Company otherCompany = this.companyFixture.createCompany();
        User admin = this.userFixture.createCompanyAdmin("admin-" + suffix + "@example.com", currentCompany);
        User user = this.userFixture.createUserWithCompany(email, currentCompany);

        String body = """
            {
              "firstname": "John",
              "lastname": "Doe",
              "companyId": "%s"
            }
            """.formatted(otherCompany.getId().toString());

        mockMvc.perform(put("/api/user/%s".formatted(user.getId().toString()))
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isBadRequest())
        ;
    }

    @Test
    void shouldForbidsUpdateOtherCompanyByCompanyAdmin() throws Exception {
        Company adminCompany = this.companyFixture.createCompany();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createCompanyAdmin("admin-" + suffix + "@example.com", adminCompany);

        String email = "pp-api-" + suffix + "@example.com";

        Company currentCompany = this.companyFixture.createCompany();
        User user = this.userFixture.createUserWithCompany(email, currentCompany);

        String body = """
        {
          "firstname": "John",
          "lastname": "Doe",
          "companyId": "%s"
        }
        """.formatted(currentCompany.getId().toString());

        mockMvc.perform(put("/api/user/%s".formatted(user.getId().toString()))
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isForbidden())
        ;
    }


    @Test
    void shouldUpdateCompanyByAdminIfEmpty() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-" + suffix + "@example.com");

        String email = "pp-api-" + suffix + "@example.com";

        User user = this.userFixture.createUserWithCompany(email, null);

        Company company = this.companyFixture.createCompany();

        String body = """
            {
              "firstname": "%s",
              "lastname": "%s",
              "companyId": "%s"
            }
        """.formatted(user.getFirstname(), user.getLastname(), company.getId().toString());

        mockMvc.perform(put("/api/user/%s".formatted(user.getId().toString()))
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(user.getId().toString()))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstname").value(user.getFirstname()))
            .andExpect(jsonPath("$.lastname").value(user.getLastname()))
            .andExpect(jsonPath("$.companyId").value(company.getId().toString()))
            .andExpect(jsonPath("$.companyName").value(company.getName()))
        ;
    }


    @Test
    void shouldThrowValidationErrorOnUserCreateWithWrongCompanyId() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = this.userFixture.createAdminOnlyRole("admin-" + suffix + "@example.com");

        String email = "pp-api-" + suffix + "@example.com";

        String body = """
            {
              "firstname": "Beata",
              "lastname": "Bezpracowa",
              "companyId": "%s"
            }
        """.formatted(UUID.randomUUID().toString());

        mockMvc.perform(post("/api/user")
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isBadRequest())
        ;
    }

    @Test
    void shouldShowOnlyCOmpanyUsers() throws Exception {
        Company companyA = this.companyFixture.createCompany();
        Company companyB = this.companyFixture.createCompany();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User userCompanyA = this.userFixture.createUserWithCompany(
            "z-andromeda_A_" + suffix + "@example.com",
            companyA
        );
        User userCompanyB = this.userFixture.createUserWithCompany(
            "a-andromeda_B_" + suffix + "@example.com",
            companyB
        );

        User companyAdminA = this.userFixture.createCompanyAdmin(
            "company-admin-A-" + suffix + "@example.com",
            companyA
        );

        mockMvc
            .perform(
                get("/api/user?search=andromeda&page=0&size=1&sort=email,asc")
                .contentType(APPLICATION_JSON)
                .with(
                    jwt()
                    .jwt(builder -> builder.subject(companyAdminA.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements", equalTo(1)))
            .andExpect(jsonPath("$.content.length()", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.content[0].id", equalTo(userCompanyA.getId().toString())))
        ;
    }

    @Test
    void shouldBlockSearchWithCompanyAdminWithoutCompany() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User companyAdminWithoutCompany = this.userFixture.createCompanyAdmin(
            "company-admin-without-company-" + suffix + "@example.com",
            this.companyFixture.createCompany()
        );

        int affectedRows = jdbcTemplate.update(
            "UPDATE sp_user SET company_id = NULL WHERE id = ?",
            companyAdminWithoutCompany.getId()
        );

        Assertions.assertEquals(1, affectedRows);

        mockMvc
            .perform(
                get("/api/user")
                .contentType(APPLICATION_JSON)
                .with(
                    jwt()
                        .jwt(builder -> builder.subject(companyAdminWithoutCompany.getId().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.message", equalTo(CompanyAdminHasNoCompanyException.COMPANY_ADMIN_HAS_NO_COMPANY)))
        ;
    }

    @Test
    void shouldThrowNotFoundWhenCompanyAdminGetOtherCompanyUserById() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Company companyA = this.companyFixture.createCompany();
        Company companyB = this.companyFixture.createCompany();

        User companyAdminA = this.userFixture.createCompanyAdmin(
            "company-admin-" +suffix + "@example.com",
            companyA
        );

        User userB = this.userFixture.createUserWithCompany(
            "B-user_" +suffix + "@example.com",
            companyB
        );
        mockMvc
            .perform(
                get("/api/user/%s".formatted(userB.getId().toString()))
                    .contentType(APPLICATION_JSON)
                    .with(
                        jwt()
                            .jwt(builder -> builder.subject(companyAdminA.getId().toString()))
                            .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                    )
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message", equalTo(UserNotFoundException.USER_NOT_FOUND_MESSAGE)))
        ;
    }

    @Test
    void shouldCompanyAdminGetOwnCompanyUserById() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Company companyA = this.companyFixture.createCompany();

        User companyAdminA = this.userFixture.createCompanyAdmin(
            "company-admin-" +suffix + "@example.com",
            companyA
        );

        User userA = this.userFixture.createUserWithCompany(
            "A-user_" +suffix + "@example.com",
            companyA
        );
        mockMvc
            .perform(
                get("/api/user/{id}", userA.getId().toString())
                .contentType(APPLICATION_JSON)
                .with(
                    jwt()
                        .jwt(builder -> builder.subject(companyAdminA.getId().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(userA.getId().toString()))
            .andExpect(jsonPath("$.email").value(userA.getEmail()))
            .andExpect(jsonPath("$.firstname").value(userA.getFirstname()))
            .andExpect(jsonPath("$.lastname").value(userA.getLastname()))
            .andExpect(jsonPath("$.companyId").value(companyA.getId().toString()))
            .andExpect(jsonPath("$.companyName").value(companyA.getName()))
        ;
    }



    @Test
    void shouldThrowNotFoundWhenCompanyAdminGetUserWithoutCompanyById() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Company companyA = this.companyFixture.createCompany();

        User companyAdminA = this.userFixture.createCompanyAdmin(
            "company-admin-" +suffix + "@example.com",
            companyA
        );

        User user = this.userFixture.createUserWithCompany(
            "B-user_" +suffix + "@example.com",
            null
        );
        mockMvc
            .perform(
                get("/api/user/{id}",user.getId().toString())
                    .contentType(APPLICATION_JSON)
                    .with(
                        jwt()
                            .jwt(builder -> builder.subject(companyAdminA.getId().toString()))
                            .authorities(new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                    )
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message", equalTo(UserNotFoundException.USER_NOT_FOUND_MESSAGE)))
        ;
    }

    @Test
    void shouldAdminWithCompanyAdminUpdateOtherCompanyUser() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Company companyA = this.companyFixture.createCompany();
        User admin = this.userFixture.createCompanyAdmin(
            "admin-" + suffix + "@example.com",
            companyA
        );
        this.userFixture.addRoleToUser(admin, Role.ADMIN);

        Company companyB = this.companyFixture.createCompany();
        User userB = this.userFixture.createUserWithCompany(
            "B-user_" +suffix + "@example.com",
            companyB
        );

        String body = """
        {
              "firstname": "Beata",
              "lastname": "Bezpracowa",
              "companyId": "%s"
        }
        """.formatted(companyB.getId().toString());

        mockMvc.perform(put("/api/user/{id}",  userB.getId().toString())
                .with(jwt()
                    .jwt(builder -> builder.subject(admin.getId().toString()))
                    .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_COMPANY_ADMIN"))
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(userB.getId().toString()))
            .andExpect(jsonPath("$.email").value(userB.getEmail()))
            .andExpect(jsonPath("$.firstname").value("Beata"))
            .andExpect(jsonPath("$.lastname").value("Bezpracowa"))
            .andExpect(jsonPath("$.companyId").value(companyB.getId().toString()))
            .andExpect(jsonPath("$.companyName").value(companyB.getName()))
        ;

    }
}