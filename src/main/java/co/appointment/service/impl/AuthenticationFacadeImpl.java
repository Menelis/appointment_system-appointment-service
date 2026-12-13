package co.appointment.service.impl;

import co.appointment.shared.constant.TokenConstants;
import co.appointment.shared.security.AuthenticationFacade;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class AuthenticationFacadeImpl implements AuthenticationFacade {
    @Override
    public Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Override
    public UUID getUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        JwtAuthenticationToken jwtAuthenticationToken = (JwtAuthenticationToken) authentication;
        Jwt jwt = jwtAuthenticationToken.getToken();
        return UUID.fromString(Objects.requireNonNull(jwt.getClaim(JwtClaimNames.SUB)));
    }

    @Override
    public List<String> getClaimAsList(final String claimName) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return List.of();
        }
        JwtAuthenticationToken jwtAuthenticationToken = (JwtAuthenticationToken) authentication;
        Jwt jwt = jwtAuthenticationToken.getToken();
        return jwt.getClaimAsStringList(claimName);
    }

    @Override
    public boolean hasRole(final String role) {
        List<String> currentUserRoles = getClaimAsList(TokenConstants.ROLES);

        return currentUserRoles.stream().anyMatch(currentUserRole -> currentUserRole.equalsIgnoreCase(role));
    }
}
