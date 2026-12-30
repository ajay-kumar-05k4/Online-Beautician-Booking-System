
package com.beautician.beautician_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.beautician.beautician_backend.filter.JwtAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .authorizeHttpRequests(auth -> auth

    // Public APIs
    .requestMatchers("/auth/**").permitAll()
    .requestMatchers(HttpMethod.GET, "/beauticians/**").permitAll()

    // Admin APIs
    .requestMatchers("/admin/**").hasRole("ADMIN")

    // Only Admin can manage beauticians
    .requestMatchers("/beauticians/**").hasRole("ADMIN")

    // Booking APIs
    .requestMatchers("/bookings/**")
    .hasAnyRole("CLIENT", "BEAUTICIAN", "ADMIN")

    // Appointment APIs
    .requestMatchers("/appointments/**")
    .hasAnyRole("CLIENT", "BEAUTICIAN", "ADMIN")

    // Report APIs
    .requestMatchers("/reports/**")
    .hasAnyRole("CLIENT", "BEAUTICIAN", "ADMIN")

    // Billing APIs
    .requestMatchers("/billing/**")
    .hasAnyRole("CLIENT", "BEAUTICIAN", "ADMIN")

    .anyRequest().authenticated()
)

            // JWT Filter
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}
