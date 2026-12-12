package com.ibrahimanas.ticketing.auth.dto;

import com.ibrahimanas.ticketing.auth.Role;
import com.ibrahimanas.ticketing.auth.UserAccount;

/** Public view of a user; never exposes the password hash. */
public record UserResponse(Long id, String name, String email, Role role) {
    public static UserResponse from(UserAccount user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
