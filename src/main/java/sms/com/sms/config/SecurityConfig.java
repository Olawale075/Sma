package sms.com.sms.config;

import org.springframework.http.HttpMethod;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.builders.WebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import sms.com.sms.service.UserService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Value("${CORS_ALLOWED_ORIGINS:}")
    private String additionalAllowedOrigins;

    private final UserDetailsService userDetailsService;

    public SecurityConfig(@Lazy UserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtFilter jwtFilter) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/payments/callback").permitAll()
                        .requestMatchers(
                                "/api/detect/**"
                        ).authenticated()
                        .requestMatchers("/api/detections/**").authenticated()
                        .requestMatchers(
                                "/payments/callback",
                                "/payments/webhook",
                                "/user/sendOtp/**",
                                "/user/CreateUser/**",
                                "/user/auth/login",
                                "/user/auth/logout",
                                "/user/reset-password/**",
                                "/user/sendOtpToEmail/**",
                                "/user/forgotPassword/**",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/gas-detectors/user/getDetector/**",
                                "/gas-detectors/device/update/**",
                                "/api/**",
                                "/sensor-stream",
                                "/gas-detectors/users/**",
                                "/camera-stream/**",
                                "/ws/**",
                                "/camera.html",
                                "/index.html",
                                "/",
                                "/css/**",
                                "/js/**"
                        )
                        .permitAll()
                        .requestMatchers("/payments/admin/**").hasAuthority("ROLE_ADMIN")
                        .requestMatchers("/payments/initiate", "/payments/status/**").authenticated()
                        .requestMatchers("/payments/**").authenticated()
                        .requestMatchers("/user/admin/**").hasAuthority("ROLE_ADMIN")
                        .requestMatchers("/gas-detectors/user/**", "/api/sensor-readings/**").hasAnyAuthority("ROLE_USER", "ROLE_ADMIN")
                        .requestMatchers("/gas-detectors/admin/**").hasAuthority("ROLE_ADMIN")
                        .requestMatchers("/admin/**").hasAuthority("ROLE_ADMIN")
                        .requestMatchers("/user/**", "/user/user-gas-details/**").hasAnyAuthority("ROLE_USER", "ROLE_ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return (web) -> web.ignoring().requestMatchers(

                new AntPathRequestMatcher("/"),
                new AntPathRequestMatcher("/index.html"),
                new AntPathRequestMatcher("/camera.html"),
                new AntPathRequestMatcher("/camera-stream"),
                new AntPathRequestMatcher("/css/**"),
                new AntPathRequestMatcher("/js/**"),
                new AntPathRequestMatcher("/images/**"),
                new AntPathRequestMatcher("/ws/**"),
                new AntPathRequestMatcher("/swagger-ui/**"),
                new AntPathRequestMatcher("/v3/api-docs/**")
        );
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager() throws Exception {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return new ProviderManager(provider);
    }


    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        List<String> allowedOrigins = new ArrayList<>(Arrays.asList(
                "http://localhost:*",
                "http://127.0.0.1:*",
                "http://192.168.*:*",
                "https://fireeyes-v2.vercel.app",
                "https://fireeyes-detector-ib01.onrender.com",
                "https://crop-disease-detector-8nqt.onrender.com",
                "https://crop-detect-aq7x.onrender.com",
                "https://agriai-elg2.onrender.com",
                "https://farmereyes.onrender.com",
                "https://github.com/gilmaimon/TinyWebsockets"
        ));
        for (String origin : additionalAllowedOrigins.split(",")) {
            if (!origin.trim().isEmpty()) {
                allowedOrigins.add(origin.trim());
            }
        }
        configuration.setAllowedOriginPatterns(allowedOrigins);

        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type"));
        configuration.setExposedHeaders(Arrays.asList("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}