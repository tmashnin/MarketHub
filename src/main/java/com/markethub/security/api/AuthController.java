package com.markethub.security.api;

import com.markethub.common.ApiException;
import com.markethub.security.domain.AppUser;
import com.markethub.security.domain.UserRole;
import com.markethub.security.repo.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    public AuthController(AppUserRepository users, PasswordEncoder encoder) { this.users = users; this.encoder = encoder; }

    public record RegisterRequest(@NotBlank @Email @Size(max=254) String email,
                                  @NotBlank @Size(max=100) String displayName,
                                  @NotBlank @Size(min=12, max=72) String password) {}
    public record UserView(UUID id, String email, String displayName, String role) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserView register(@Valid @RequestBody RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw ApiException.badRequest("PASSWORD_TOO_LONG", "Пароль слишком длинный для выбранного хеширования");
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email))
            throw ApiException.conflict("EMAIL_ALREADY_EXISTS", "Учетная запись с таким email уже существует");
        AppUser user = users.saveAndFlush(new AppUser(email, request.displayName(), encoder.encode(request.password()), UserRole.CUSTOMER));
        return view(user);
    }

    @GetMapping("/me")
    public UserView me(org.springframework.security.core.Authentication authentication) {
        AppUser user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        return view(user);
    }

    private UserView view(AppUser user) { return new UserView(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole().name()); }
}
