package pl.net.karion.SpotRacer.user.api.controller;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record UpdateUserRequest(
        @NotBlank
        String firstname,

        @NotBlank
        String lastname,

        UUID companyId
) {
}
