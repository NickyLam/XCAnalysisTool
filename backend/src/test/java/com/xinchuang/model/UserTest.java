package com.xinchuang.model;

import com.xinchuang.enums.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void shouldCreateUser() {
        User user = User.builder()
            .username("testuser")
            .email("test@example.com")
            .passwordHash("hashedPassword")
            .role(Role.ANALYST)
            .build();

        assertEquals("testuser", user.getUsername());
        assertEquals("test@example.com", user.getEmail());
        assertEquals(Role.ANALYST, user.getRole());
        assertTrue(user.isActive());
    }

    @Test
    void shouldGetAuthorities() {
        User user = User.builder()
            .username("admin")
            .passwordHash("pass")
            .role(Role.ADMIN)
            .build();

        assertEquals(1, user.getAuthorities().size());
        assertEquals("ROLE_ADMIN", user.getAuthorities().iterator().next().getAuthority());
    }
}
