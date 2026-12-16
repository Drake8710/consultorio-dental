package mx.sonrisa.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRequest(@NotBlank String username,@NotBlank String fullName,@Email String email,
    @Size(min=12) String password,@NotBlank String role,Boolean active) {}
