package com.example.cinema.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.cinema.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class UserAccessServiceTest {
    private final UserAccessService service = new UserAccessService();

    @Test
    void acceptsCurrentUserId() {
        AppUserPrincipal principal = principal(7L);

        assertThat(service.requireCurrentUser(7L, principal)).isEqualTo(7L);
        assertThat(service.resolveCurrentUser(null, principal)).isEqualTo(7L);
        assertThat(service.resolveCurrentUser(7L, principal)).isEqualTo(7L);
    }

    @Test
    void rejectsAnotherUserId() {
        AppUserPrincipal principal = principal(7L);

        assertThatThrownBy(() -> service.requireCurrentUser(9L, principal))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("forbidden");
        assertThatThrownBy(() -> service.resolveCurrentUser(9L, principal))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("forbidden");
    }

    private static AppUserPrincipal principal(Long userId) {
        User user = new User("user" + userId, "user" + userId + "@example.com", "hash");
        try {
            var idField = User.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(user, userId);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
        return new AppUserPrincipal(user);
    }
}
