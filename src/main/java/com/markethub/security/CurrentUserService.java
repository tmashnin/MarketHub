package com.markethub.security;

import com.markethub.common.ApiException;
import com.markethub.security.domain.AppUser;
import com.markethub.security.repo.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {
    private final AppUserRepository users;
    public CurrentUserService(AppUserRepository users) { this.users = users; }
    public AppUser require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal()))
            throw ApiException.forbidden("AUTH_REQUIRED", "Требуется вход");
        return users.findByEmailIgnoreCase(authentication.getName())
            .orElseThrow(() -> ApiException.forbidden("USER_NOT_FOUND", "Пользователь не найден"));
    }
}
