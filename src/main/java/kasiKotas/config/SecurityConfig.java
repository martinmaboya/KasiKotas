package kasiKotas.config;


import kasiKotas.security.JwtAuthFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.MediaType;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthFilter jwtAuthFilter;

    @Bean
    public org.springframework.web.cors.CorsConfigurationSource corsConfigurationSource() {
        org.springframework.web.cors.CorsConfiguration configuration = new org.springframework.web.cors.CorsConfiguration();

        // Use wildcard origin patterns to prevent strict CORS mismatches in hosted environments.
        configuration.setAllowedOriginPatterns(java.util.List.of(
            "https://*",
            "http://localhost:*",
            "http://127.0.0.1:*"
        ));

        configuration.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(java.util.List.of("*"));
        configuration.setExposedHeaders(java.util.List.of("Authorization"));
        configuration.setAllowCredentials(true); // ✅ safe now since we’re not using "*"
        configuration.setMaxAge(3600L);

        org.springframework.web.cors.UrlBasedCorsConfigurationSource source =
                new org.springframework.web.cors.UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeHttpRequests(authz -> authz
            // Allow all CORS preflight requests through before the JWT filter sees them
            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
            .requestMatchers(HttpMethod.GET,
                "/api/products/get-all",
                "/api/products/*/image",
                "/api/products/*/reviews",
                "/api/products/*/reviews/summary"
            ).permitAll()
            .requestMatchers(
                "/",
                "/home",
                "/auth/**",
                "/public/**",
                "/register",
                "/api/users/register",
                "/product-images/**",
                "/api/extras",
                "/api/sauces",
                "/api/promo-codes/validate/**",
                "/api/promo-codes/use/**",
                "/api/auth/forgot-password",
                "/api/auth/reset-password",
                "/api/auth/reset-password-with-otp",
                "/api/auth/verify-otp",
                "/api/auth/user-firstname",
                "/api/auth/login",
                "/api/auth/refresh",
                "/api/auth/logout",
                "/api/auth/passkey/login/options",
                "/api/auth/passkey/login/verify",
                "/api/auth/get-reset-token",
                "/api/auth/reset-password-by-email",
                "/api/auth/google",
                "/api/auth/facebook",
                "/api/auth/oauth/status",
                "/api/auth/passkey/register/options",
                "/api/auth/passkey/register/verify",
                "/api/yoco/webhook",
                "/api/automation/reset-daily-limit",
                "/api/orders/guest/place",
                "/api/orders/track/**"
            ).permitAll()
             .anyRequest().authenticated()
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                    .authenticationEntryPoint((request, response, exception) -> {
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                        response.getWriter().write(
                            "{\"message\":\"Authentication is required.\",\"code\":\"AUTHENTICATION_REQUIRED\"}"
                        );
                    })
                    .accessDeniedHandler((request, response, exception) -> {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                        response.getWriter().write(
                            "{\"message\":\"You do not have permission to perform this action.\",\"code\":\"FORBIDDEN\"}"
                        );
                    })
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
