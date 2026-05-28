package com.example.cinema.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class UserAccessService {
    public Long requireCurrentUser(Long requestedUserId, AppUserPrincipal principal) {
        Long currentUserId = currentUserId(principal);
        if (!currentUserId.equals(requestedUserId)) {
            throw new AccessDeniedException("Access to another user's data is forbidden");
        }
        return currentUserId;
    }

    public Long resolveCurrentUser(Long requestedUserId, AppUserPrincipal principal) {
        Long currentUserId = currentUserId(principal);
        if (requestedUserId == null) {
            return currentUserId;
        }
        if (!currentUserId.equals(requestedUserId)) {
            throw new AccessDeniedException("Access to another user's data is forbidden");
        }
        return currentUserId;
    }

    private static Long currentUserId(AppUserPrincipal principal) {
        if (principal == null || principal.user() == null || principal.user().getId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        return principal.user().getId();
    }
}
