package com.molinex.platform.iam.infrastructure.authorization.sfs.configuration;

import com.molinex.platform.iam.application.internal.outboundservices.tokens.TokenService;
import com.molinex.platform.iam.domain.repositories.MillRepository;
import com.molinex.platform.iam.infrastructure.authorization.sfs.pipeline.*;
import com.molinex.platform.iam.infrastructure.hashing.bcrypt.BCryptHashingService;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.beans.factory.annotation.Value;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfiguration {
    private final UserDetailsService users;
    private final TokenService tokens;
    private final BCryptHashingService hashing;
    private final UnauthorizedRequestHandlerEntryPoint unauthorized;
    private final ForbiddenRequestHandler forbidden;
    private final MillRepository mills;

    public WebSecurityConfiguration(
            @Qualifier("defaultUserDetailsService") UserDetailsService users,
            TokenService tokens, BCryptHashingService hashing,
            UnauthorizedRequestHandlerEntryPoint unauthorized, ForbiddenRequestHandler forbidden, MillRepository mills) {
        this.users = users;
        this.tokens = tokens;
        this.hashing = hashing;
        this.unauthorized = unauthorized;
        this.forbidden = forbidden;
        this.mills = mills;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new PasswordEncoder() {
            @Override public String encode(CharSequence password) { return hashing.encode(password.toString()); }
            @Override public boolean matches(CharSequence password, String encoded) {
                return password != null && hashing.matches(password.toString(), encoded);
            }
        };
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${molinex.security.allowed-origins:*}") String allowedOrigins) {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(allowedOrigins.split(",")).map(String::trim)
                .filter(value -> !value.isEmpty()).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Accept-Language", "X-Purchase-Token"));
        cors.setExposedHeaders(List.of("Location", "WWW-Authenticate"));
        cors.setAllowCredentials(false);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.cors(cors -> {})
                .csrf(csrf -> csrf.disable())
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .logout(logout -> logout.disable())
                .requestCache(cache -> cache.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                .authorizeHttpRequests(routes -> routes
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/v1/purchases", "/api/v1/purchases/*", "/api/v1/purchases/*/checkout", "/api/v1/purchases/*/cancel").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/tokens", "/api/v1/commercial-inquiries", "/api/v1/registrations", "/api/v1/payments/stripe/webhook").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/plans", "/api/v1/plans/**").permitAll()
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html",
                                "/swagger-ui/**", "/swagger-resources/**", "/webjars/**").permitAll()
                        .anyRequest().authenticated())
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(new BearerAuthorizationRequestFilter(tokens, users, mills),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
