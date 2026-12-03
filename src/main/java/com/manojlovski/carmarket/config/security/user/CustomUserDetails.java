package com.manojlovski.carmarket.config.security.user;

import com.manojlovski.carmarket.model.enums.Role;
import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
@Setter
public class CustomUserDetails implements UserDetails {

    private String accountId;

    private String username;

    private String email;

    private String password;

    private String customerId;

    private Role role;

    private boolean blocked;

    // Not part of isEnabled(), which is only for blocking: an unconfirmed account can still log in and look around
    private boolean emailVerified;

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    // A blocked account is disabled, so Spring Security refuses its login (see SecurityConfig)
    @Override
    public boolean isEnabled() {
        return !blocked;
    }

    // Admins get ROLE_ADMIN, which /api/admin/** requires; everyone else gets nothing extra
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return role == Role.ADMIN ? List.of(new SimpleGrantedAuthority(Role.ADMIN.authority())) : List.of();
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }
}
