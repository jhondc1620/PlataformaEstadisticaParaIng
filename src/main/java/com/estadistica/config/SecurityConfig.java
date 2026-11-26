package com.estadistica.config;

import com.estadistica.service.UsuarioDetailsService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            UsuarioDetailsService usuarioDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(usuarioDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DaoAuthenticationProvider authenticationProvider)
            throws Exception {

        http
            .authenticationProvider(authenticationProvider)

            .authorizeHttpRequests(auth -> auth

            		.requestMatchers(
            			    "/", "/login", "/registro",
            			    "/recuperar-password", "/restablecer-password",
            			    "/css/**", "/js/**", "/images/**",
            			    "/favicon.ico"
            			).permitAll()

                .requestMatchers("/admin/**")
                    .hasRole("ADMIN")

                .requestMatchers("/docente/**")
                    .hasRole("DOCENTE")

                .requestMatchers("/dashboard", "/dashboard/**")
                    .hasRole("ESTUDIANTE")

                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")

                .successHandler((request, response, authentication) -> {

                    boolean esAdmin = authentication.getAuthorities()
                        .stream()
                        .anyMatch(a ->
                            a.getAuthority().equals("ROLE_ADMIN"));

                    boolean esDocente = authentication.getAuthorities()
                        .stream()
                        .anyMatch(a ->
                            a.getAuthority().equals("ROLE_DOCENTE"));

                    String destino;

                    if (esAdmin) {
                        destino = "/admin/dashboard";
                    } else if (esDocente) {
                        destino = "/docente/dashboard";
                    } else {
                        destino = "/dashboard";
                    }

                    response.sendRedirect(
                        request.getContextPath() + destino
                    );
                })

                .failureUrl("/login?error=true")
                .permitAll()
            )

            .logout(logout -> logout
            	    .logoutUrl("/logout")
            	    .logoutSuccessUrl("/login?logout=true")
            	    .invalidateHttpSession(true)
            	    .clearAuthentication(true)
            	    .deleteCookies("JSESSIONID")
            	    .permitAll()
            );

        return http.build();
    }
}
