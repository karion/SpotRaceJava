package pl.net.karion.SpotRacer.user.service;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import pl.net.karion.SpotRacer.company.exception.CompanyNotFound;
import pl.net.karion.SpotRacer.company.model.Company;
import pl.net.karion.SpotRacer.company.model.CompanyRepository;
import pl.net.karion.SpotRacer.security.model.CurrentUser;
import pl.net.karion.SpotRacer.security.service.CurrentUserProvider;
import pl.net.karion.SpotRacer.user.api.controller.CreateUserRequest;
import pl.net.karion.SpotRacer.user.api.controller.UpdateUserRequest;
import pl.net.karion.SpotRacer.user.api.controller.UserResponse;
import pl.net.karion.SpotRacer.user.exception.*;
import pl.net.karion.SpotRacer.user.model.Role;
import pl.net.karion.SpotRacer.user.model.User;
import pl.net.karion.SpotRacer.user.model.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final CompanyRepository companyRepository;

    public UserService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        CurrentUserProvider currentUserProvider,
        CompanyRepository companyRepository
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
        this.companyRepository = companyRepository;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserEmailTakenException();
        }

        Company company = (request.getCompanyId() != null)?
            this.companyRepository.findById(request.getCompanyId()).orElseThrow(CompanyNotFound::new) :
            null
        ;

        this.checkCompanyChangePermission(null, company);

        String encodedPassword = this.passwordEncoder.encode(request.getPassword());
        User user = new User(
            UUID.randomUUID(),
            request.getEmail(),
            encodedPassword,
            request.getFirstname(),
            request.getLastname(),
            company
        );

        user.addRole(Role.USER);

        try {
            User savedUser = userRepository.saveAndFlush(user);

            return UserMapper.toResponse(savedUser);

        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException cve) {
                if ("uc_user_email".equals(cve.getConstraintName())) {
                    throw new UserEmailTakenException();
                }
            }
            throw ex;
        }
    }

    private void checkUpdateCompanyChangePermission(Company currentCompany, Company newCompany) throws IllegalStateException {
        CurrentUser currentUser = this.currentUserProvider.currentUser();

        if (currentUser.hasRole(Role.ADMIN)) {

        } else if (currentUser.hasRole(Role.COMPANY_ADMIN)) {
            if (currentCompany == null) {
                throw new CantSetOtherCompanyThenOwnException();
            }
            User fullCurrentUser = this.userRepository.findById(currentUser.id()).orElse(null);

            if (!fullCurrentUser.getCompany().getId().equals(currentCompany.getId())) {
                throw new CantSetOtherCompanyThenOwnException();
            }
        }

        this.checkCompanyChangePermission(currentCompany, newCompany);
    }

    private void checkCompanyChangePermission(Company currentCompany, Company newCompany) throws IllegalStateException {

        CurrentUser currentUser = this.currentUserProvider.currentUser();

        if (currentCompany != null) {
            if (newCompany == null || !currentCompany.getId().equals(newCompany.getId())) {
                throw new CantChangeCompanyException();
            }
        }

        if (currentUser.hasRole(Role.ADMIN)) {
            return;
        }

        if (currentUser.hasRole(Role.COMPANY_ADMIN)) {
            User fullCurrentUser = this.userRepository.findById(currentUser.id()).orElse(null);

            if (newCompany == null || !fullCurrentUser.getCompany().getId().equals(newCompany.getId())) {
                throw new CantSetOtherCompanyThenOwnException();
            }
            return;
        }

        throw new IllegalStateException("Program beyond the supported roles");
    }

    public UserResponse getById(UUID id) {
        CurrentUser currentUser = this.currentUserProvider.currentUser();
        User fullCurrentUser = this.userRepository.findById(currentUser.id()).orElse(null);

        if (fullCurrentUser == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Logged user is incorrect");
        }

        User user;

        if (currentUser.hasRole(Role.ADMIN)) {

            user = userRepository.findById(id)
                .orElseThrow(UserNotFoundException::new);

        } else if (currentUser.hasRole(Role.COMPANY_ADMIN)) {
            if (!fullCurrentUser.hasCompany()) {
                throw new CompanyAdminHasNoCompanyException();
            }
            user = userRepository.findByIdAndCompany(id, fullCurrentUser.getCompany())
                .orElseThrow(UserNotFoundException::new);
        } else {
            throw new UserNotFoundException();
        }

        return UserMapper.toResponse(user);

    }

    public Page<UserResponse> getUsers(String search, Pageable pageable) {
        CurrentUser currentUser = this.currentUserProvider.currentUser();
        User fullCurrentUser = this.userRepository.findById(currentUser.id()).orElse(null);

        if (fullCurrentUser == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Logged user is incorrect");
        }

        Specification<User> spec = Specification
            .where(UserSpecifications.hasFirstname(search))
            .or(UserSpecifications.hasLastname(search))
            .or(UserSpecifications.hasEmail(search));

        if (!currentUser.hasRole(Role.ADMIN)) {
            if (!fullCurrentUser.hasCompany()) {
                throw new CompanyAdminHasNoCompanyException();
            }
            spec = spec.and(UserSpecifications.hasCompany(fullCurrentUser.getCompany()));
        }

        return userRepository.findAll(spec, pageable)
                .map(UserMapper::toResponse);
    }

    public UserResponse update(UUID id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(UserNotFoundException::new);

        Company company = (request.companyId() != null) ?
            this.companyRepository.findById(request.companyId()).orElseThrow(CompanyNotFound::new):
            null
        ;

        this.checkUpdateCompanyChangePermission(user.getCompany(), company);

        user.setFirstname(request.firstname());
        user.setLastname(request.lastname());
        if (company != null) {
            user.setCompany(company);
        }

        User savedUser = userRepository.save(user);

        return UserMapper.toResponse(savedUser);
    }
}