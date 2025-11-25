package com.example.Cleanus.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // 개발 중 POST 테스트용
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/email-verification/**",
                                "/api/register",
                                "/api/login",
                                "/api/majors"
                        ).permitAll()
                        .anyRequest().permitAll() // 나중에 authenticated()로 바꾸면 로그인 보호 가능
                )
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}