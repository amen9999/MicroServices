package com.library.gateway.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("app.security")
public record SecurityProperties(
        @NotNull @Size(min = 32, message = "must have at least 32 characters") String jwtSecret,
        @NotBlank String username,
        @NotBlank String password,
        @NotNull Duration tokenLifetime) {

    @Override
    public String toString() {
        return "SecurityProperties[username=" + username + ", secrets hidden]";
    }
}
