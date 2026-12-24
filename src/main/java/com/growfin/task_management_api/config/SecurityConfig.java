// DAY 2 - Email Job Dashboard
// DAY 2 - Modified for Mini Project 3
// Changes: Allow the fake provider only in the local gateway profile and restrict it elsewhere.
package com.growfin.task_management_api.config;

import com.growfin.task_management_api.security.SecurityErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityErrorHandler errors, Environment environment) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> {
                    // DAY 2 - Transactional Outbox
                    if (environment.acceptsProfiles(Profiles.of("gateway & !prod"))) {
                        auth.requestMatchers(HttpMethod.POST, "/mock/email").permitAll();
                        // DAY 2 - Email Job Dashboard: only the UI assets are public.
                        auth.requestMatchers(HttpMethod.GET, "/", "/index.html", "/style.css", "/app.js").permitAll();
                    } else {
                        auth.requestMatchers("/", "/index.html", "/style.css", "/app.js",
                                "/api/admin/jobs/demo").denyAll();
                    }
                    auth.requestMatchers("/mock/**").denyAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/users").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        .anyRequest().authenticated();
                })
                .exceptionHandling(ex -> ex.authenticationEntryPoint(errors).accessDeniedHandler(errors))
                .oauth2ResourceServer(oauth -> oauth
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors)
                        .jwt(Customizer.withDefaults()))
                .build();
    }
}
