package com.manojlovski.carmarket.config.security.context;

import com.manojlovski.carmarket.config.exception.ForbiddenException;
import com.manojlovski.carmarket.config.security.user.CustomUserDetails;
import com.manojlovski.carmarket.model.enums.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class SecurityPrincipalImpl implements SecurityContext{

    @Override
    public Principal getPrincipal() {
        CustomUserDetails userDetails = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return new Principal(
                userDetails.getAccountId(),
                userDetails.getEmail(),
                userDetails.getUsername(),
                userDetails.getCustomerId(),
                userDetails.isEmailVerified()
        );
    }

    @Override
    public void requireVerifiedEmail() {
        if (!getPrincipal().isEmailVerified()) {
            throw new ForbiddenException(EMAIL_NOT_VERIFIED);
        }
    }

    @Override
    public boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> Role.ADMIN.authority().equals(authority.getAuthority()));
    }

}
