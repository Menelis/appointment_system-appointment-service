package co.appointment.config;

import co.appointment.shared.constant.RoleConstants;
import co.appointment.shared.constant.TokenConstants;
import co.appointment.shared.dto.ResourceServerProperties;
import co.appointment.shared.util.SharedJwtUtils;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;

@Profile({"!test & !integration"})
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(final HttpSecurity http, final AppConfigProperties appConfigProperties) {
        return http.cors(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorizeRequests -> authorizeRequests
                        .requestMatchers(appConfigProperties.getWhiteList())
                        .permitAll()
                        .requestMatchers(appConfigProperties.getAdminRoutes())
                        .hasAnyRole(RoleConstants.ADMIN_ROLE, RoleConstants.TELLER_ROLE)
                        .anyRequest()
                        .authenticated())
                .oauth2ResourceServer((oath2) -> oath2.authenticationManagerResolver(
                        authenticationManagerResolver(appConfigProperties.getResourceServer())))
                .build();
    }

    private JwtIssuerAuthenticationManagerResolver authenticationManagerResolver(
            final ResourceServerProperties properties) {
        properties.getIdentityProviders().forEach(this::validateIdentityProvider);

        final Map<String, AuthenticationManager> authenticationManagerMap = properties.getIdentityProviders().stream()
                .collect(Collectors.toMap(
                        ResourceServerProperties.IdentityProvider::getIssuerUri, this::authenticationManager));
        return new JwtIssuerAuthenticationManagerResolver(authenticationManagerMap::get);
    }

    private AuthenticationManager authenticationManager(
            final ResourceServerProperties.IdentityProvider identityProvider) {
        final JwtAuthenticationProvider jwtAuthenticationProvider = new JwtAuthenticationProvider(
                jwtDecoder(identityProvider.getIssuerUri(), identityProvider.getAudiences()));
        jwtAuthenticationProvider.setJwtAuthenticationConverter(jwtAuthenticationConverter());

        return jwtAuthenticationProvider::authenticate;
    }

    void validateIdentityProvider(final ResourceServerProperties.IdentityProvider identityProvider) {
        final List<String> audiences = normalizeAudiences(identityProvider.getAudiences());

        if (audiences.isEmpty()) {
            throw new IllegalArgumentException("Identity provider [%s] must define at least one non-blank audience"
                    .formatted(identityProvider.getIssuerUri()));
        }
        identityProvider.setAudiences(audiences);
    }

    JwtDecoder jwtDecoder(final String issuerUri, final List<String> audiences) {
        NimbusJwtDecoder jwtDecoder = JwtDecoders.fromIssuerLocation(issuerUri);

        OAuth2TokenValidator<Jwt> audienceValidator = audienceClaimValidator(audiences);
        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuerUri);
        OAuth2TokenValidator<Jwt> withAudience = new DelegatingOAuth2TokenValidator<>(withIssuer, audienceValidator);

        jwtDecoder.setJwtValidator(withAudience);

        return jwtDecoder;
    }

    OAuth2TokenValidator<Jwt> audienceClaimValidator(final List<String> audiences) {
        final List<String> normalizedAudiences = normalizeAudiences(audiences);

        return new JwtClaimValidator<List<String>>(
                JwtClaimNames.AUD, (aud) -> aud != null && !Collections.disjoint(aud, normalizedAudiences));
    }

    List<String> normalizeAudiences(final List<String> audiences) {
        if (audiences == null) {
            return List.of();
        }

        return audiences.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        final JwtGrantedAuthoritiesConverter grantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        grantedAuthoritiesConverter.setAuthorityPrefix(TokenConstants.AUTHORITY_PREFIX);
        grantedAuthoritiesConverter.setAuthoritiesClaimName(TokenConstants.ROLES);

        final JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(grantedAuthoritiesConverter);

        return jwtAuthenticationConverter;
    }
}
