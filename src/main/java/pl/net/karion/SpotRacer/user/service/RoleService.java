package pl.net.karion.SpotRacer.user.service;

import ch.qos.logback.core.net.SyslogOutputStream;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pl.net.karion.SpotRacer.company.model.CompanyRepository;
import pl.net.karion.SpotRacer.security.model.CurrentUser;
import pl.net.karion.SpotRacer.security.service.CurrentUserProvider;
import pl.net.karion.SpotRacer.user.api.controller.UserResponse;
import pl.net.karion.SpotRacer.user.exception.*;
import pl.net.karion.SpotRacer.user.model.Role;
import pl.net.karion.SpotRacer.user.model.User;
import pl.net.karion.SpotRacer.user.model.UserRepository;

import java.util.Set;
import java.util.UUID;

@Service
public class RoleService {
    private final UserRepository userRepository;
    private final CurrentUserProvider currentUserProvider;

    public RoleService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        CurrentUserProvider currentUserProvider,
        CompanyRepository companyRepository
    ) {
        this.userRepository = userRepository;
        this.currentUserProvider = currentUserProvider;
    }

    public UserResponse addRole(UUID id, Set<Role> roles) {
        User user = userRepository.findById(id)
            .orElseThrow(UserNotFoundException::new);

        this.checkUserRoleChangePermission(user, roles);

        roles.forEach(user::addRole);

        User savedUser = userRepository.save(user);

        return UserMapper.toResponse(savedUser);
    }

    private void checkUserRoleChangePermission(User user, Set<Role> roles) {
        CurrentUser currentUser = this.currentUserProvider.currentUser();

        if (currentUser.hasRole(Role.ADMIN)) {
            return;
        }

        if  (currentUser.hasRole(Role.COMPANY_ADMIN)) {
            User fullCurrentUser = this.userRepository.findById(currentUser.id()).orElse(null);

            if (fullCurrentUser == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Logged user is incorrect");
            }

            if (fullCurrentUser.getCompany() == null) {
                throw new CompanyAdminHasNoCompanyException();
            }

            if (user.getCompany() == null) {
                throw new CantChangeUserFromOtherCompanyException();
            }

            if (!user.getCompany().getId().equals(fullCurrentUser.getCompany().getId())) {
                throw new CantChangeUserFromOtherCompanyException();
            }

            if (roles == null) {
                return;
            }

            if (roles.contains(Role.ADMIN)) {
                throw new OnlyAdminCanSetAdminException();
            }

            return;
        }

        throw new CantChangeUserFromOtherCompanyException();
    }

    public UserResponse removeRole(UUID id, Set<Role> roles) {
        User user = userRepository.findById(id)
            .orElseThrow(UserNotFoundException::new);

        this.checkUserRoleChangePermission(user, roles);

        roles.forEach(user::removeRole);

        if ((long) user.getRoles().size() < 1) {
            throw new UserMustHaveRoleException();
        }

        User savedUser = userRepository.save(user);

        return UserMapper.toResponse(savedUser);
    }
}
