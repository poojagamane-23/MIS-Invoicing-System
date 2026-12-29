package com.codeb.ims.auth;

import org.springframework.context.annotation.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.context.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    AuthenticationManager authenticationManager(
            AuthService users, PasswordEncoder encoder) {

        DaoAuthenticationProvider dao =
                new DaoAuthenticationProvider(users);

        dao.setPasswordEncoder(encoder);

        return new ProviderManager(dao);
    }

    @Bean
    SecurityContextRepository contextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain security(
            HttpSecurity http,
            SecurityContextRepository repository,
            UserAccountRepository users) throws Exception {

        http.cors(Customizer.withDefaults())

            .csrf(csrf -> csrf.csrfTokenRepository(
                    new HttpSessionCsrfTokenRepository()))

            .securityContext(c -> c
                    .securityContextRepository(repository)
                    .requireExplicitSave(true))

            .addFilterAfter(
                    new AccountSessionFilter(users),
                    SecurityContextHolderFilter.class)

            .exceptionHandling(e -> e

                .authenticationEntryPoint((req, res, ex) -> {
                    res.setStatus(401);
                    res.setContentType("application/json");
                    res.getWriter().write(
                        "{\"message\":\"Please log in.\"}");
                })

                .accessDeniedHandler((req, res, ex) -> {
                    res.setStatus(403);
                    res.setContentType("application/json");
                    res.getWriter().write(
                        "{\"message\":\"Access denied or invalid CSRF token.\"}");
                })
            )

            .authorizeHttpRequests(a -> a

                .requestMatchers(
                        HttpMethod.OPTIONS, "/**"
                ).permitAll()

                // NEW: Allow React frontend on Render
                .requestMatchers(
                        HttpMethod.GET,
                        "/",
                        "/index.html",
                        "/assets/**",
                        "/favicon.ico"
                ).permitAll()

                .requestMatchers(
                        "/api/health",
                        "/api/auth/csrf"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/auth/register",
                        "/api/auth/login",
                        "/api/auth/verify",
                        "/api/auth/resend",
                        "/api/auth/forgot",
                        "/api/auth/reset"
                ).permitAll()

                .requestMatchers(
                        "/api/auth/me",
                        "/api/auth/logout"
                ).authenticated()

                .requestMatchers(
                        "/api/admin/**",
                        "/api/employees/**",
                        "/api/attendance/**",
                        "/api/leaves/**",
                        "/api/payroll/**",
                        "/api/reports/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/groups/**",
                        "/api/chains/**",
                        "/api/brands/**",
                        "/api/subzones/**"
                ).hasAnyRole("ADMIN", "SALES")

                .requestMatchers(
                        "/api/groups/**",
                        "/api/chains/**",
                        "/api/brands/**",
                        "/api/subzones/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                        "/api/clients/**",
                        "/api/sales/**",
                        "/api/estimates/**",
                        "/api/payments/**",
                        "/api/invoices/**",
                        "/api/dashboard"
                ).hasAnyRole("ADMIN", "SALES")

                .anyRequest().denyAll()
            )

            .logout(l -> l
                    .logoutUrl("/api/auth/logout")
                    .invalidateHttpSession(true)
                    .clearAuthentication(true)
                    .deleteCookies("JSESSIONID")
                    .logoutSuccessHandler(
                            (req, res, a) -> res.setStatus(204))
            );

        return http.build();
    }
}