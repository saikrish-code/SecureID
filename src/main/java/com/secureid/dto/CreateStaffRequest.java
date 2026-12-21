package com.secureid.dto;

import com.secureid.model.StaffRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateStaffRequest(
        @NotBlank @Size(min = 3, max = 50)
        @Pattern(regexp = "[A-Za-z0-9._-]+", message = "may contain only letters, digits, '.', '_' and '-'")
        String username,

        // BCrypt only reads the first 72 bytes, so cap at 72 and allow ASCII only (1 char = 1 byte).
        @NotBlank @Size(min = 12, max = 72)
        @Pattern(regexp = "\\p{ASCII}*", message = "must be ASCII characters only")
        String password,

        @NotNull StaffRole role) {
}
