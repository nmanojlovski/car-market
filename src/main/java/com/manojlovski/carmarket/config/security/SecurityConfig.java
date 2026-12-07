package com.manojlovski.carmarket.config.security;

import com.manojlovski.carmarket.model.enums.Role;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import java.io.IOException;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    // What a blocked account is told when it tries to log in. The web page looks for it to show its own text.
    public static final String BLOCKED_MESSAGE = "This account has been blocked";

    private final UserDetailsService userDetailsService;
    private final LoginThrottle loginThrottle;
    private final ClientIp clientIp;
    private final LoginTokens loginTokens;

    @Bean
    public SecurityFilterChain basicAuthFilterChain(HttpSecurity http) throws Exception {
        return http
                // Made here rather than as a bean: Spring Boot would also run a Filter bean on every request,
                // outside Spring Security
                .addFilterBefore(new LoginThrottleFilter(loginThrottle, clientIp), BasicAuthenticationFilter.class)
                .addFilterBefore(new LoginTokenFilter(loginTokens), BasicAuthenticationFilter.class)
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Error responses are rendered on a second dispatch to /error. Without this, a failed
                        // sign-up (400, 409) reached /error anonymously and came back as 401 instead.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Admins only: 401 when not logged in, 403 for everyone else
                        .requestMatchers(SecurityPatterns.ADMIN).hasRole(Role.ADMIN.name())
                        .requestMatchers(SecurityPatterns::isWebPage).permitAll()
                        .requestMatchers(HttpMethod.GET, SecurityPatterns.PUBLIC_READ).permitAll()
                        .requestMatchers(HttpMethod.POST, SecurityPatterns.ACCOUNT).permitAll()
                        .requestMatchers(HttpMethod.POST, SecurityPatterns.LOGIN).permitAll()
                        .requestMatchers(SecurityPatterns.ALL).authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint(SecurityConfig::refuseLogin))
                .build();
    }

    // Logs people in with the password check first and the "is this account blocked" check after it, so that
    // "blocked" is only ever said to someone who knows the password, not to anyone guessing usernames.
    // Being the only AuthenticationProvider bean, it is also the one Spring Security uses for HTTP Basic.
    @Bean
    public DaoAuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(passwordEncoder);
        provider.setUserDetailsService(userDetailsService);
        provider.setPreAuthenticationChecks(user -> {
        });
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());
        return provider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Answers a missing or failed login with 401. A blocked account gets its own message. Requests from the web
    // page (marked with X-Requested-With) get no WWW-Authenticate header, which would make the browser pop up
    // its own login box; other clients get it, as HTTP Basic expects.
    private static void refuseLogin(HttpServletRequest request, HttpServletResponse response,
                                    AuthenticationException exception) throws IOException {
        // Counted by LoginThrottleFilter. A wrong username comes as BadCredentialsException too.
        if (exception instanceof BadCredentialsException) {
            request.setAttribute(LoginThrottleFilter.WRONG_PASSWORD, true);
        }
        if (exception instanceof DisabledException) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), BLOCKED_MESSAGE);
            return;
        }
        if (!"XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"Realm\"");
        }
        response.sendError(HttpStatus.UNAUTHORIZED.value(), HttpStatus.UNAUTHORIZED.getReasonPhrase());
    }
}
