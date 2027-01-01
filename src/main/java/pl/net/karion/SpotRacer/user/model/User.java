package pl.net.karion.SpotRacer.user.model;

import jakarta.persistence.*;
import pl.net.karion.SpotRacer.company.model.Company;
import pl.net.karion.SpotRacer.user.exception.CantSetCompanyAdminWithoutCompanyException;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity(name = "sp_user")
public class User {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(
            name = "password_hash",
            nullable = false
    )
    private String passwordHash;

    private String firstname;

    private String lastname;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "sp_user_roles",
            joinColumns = @JoinColumn(name = "user_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Set<Role> roles = new HashSet<Role>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;

    protected User() {
        // wymagane przez JPA
    }

    public User(
        UUID id,
        String email,
        String passwordHash,
        String firstname,
        String lastname,
        Company company
    ) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.firstname = firstname;
        this.lastname = lastname;
        this.company = company;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return this.passwordHash;
    }

    public String getFirstname() {
        return firstname;
    }

    public String getLastname() {
        return lastname;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setFirstname(String firstname) {
        this.firstname = firstname;
    }

    public void setLastname(String lastname) {
        this.lastname = lastname;
    }

    public void addRole(Role role) {
        if (role == Role.COMPANY_ADMIN && !hasCompany()) {
            throw new CantSetCompanyAdminWithoutCompanyException();
        }

        roles.add(role);
    }

    public void removeRole(Role role) {
        roles.remove(role);
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    public Set<Role> getRoles() {
        return Set.copyOf(roles);
    }

    public String getFullname() {
        return this.firstname + " " + this.lastname;
    }

    public Company getCompany() {
        return company;
    }

    public void setCompany(Company company) {
        this.company = company;
    }

    public boolean hasCompany() {
        return company != null;
    }
}
