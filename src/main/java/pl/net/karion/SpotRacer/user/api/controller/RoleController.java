package pl.net.karion.SpotRacer.user.api.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pl.net.karion.SpotRacer.user.service.RoleService;

@Tag(name = "Users", description = "Operacje na użytkownikach")
@RestController
@RequestMapping("/api/user")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'COMPANY_ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/{id}/role")
    public UserResponse addRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRolesRequest request
    ) {
        return roleService.addRole(id, request.roles());
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'COMPANY_ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}/role")
    public UserResponse removeRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRolesRequest request
    ) {
        return roleService.removeRole(id, request.roles());
    }
}
