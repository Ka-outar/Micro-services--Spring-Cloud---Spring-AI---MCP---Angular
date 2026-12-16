package net.misbah.creditservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Les droits sont appliques cote serveur : un client ne peut ni acceder au tableau de bord,
 * ni prendre une decision, quelle que soit l'interface utilisee.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Appels du bot Telegram : proteges par la cle technique (voir BotKeyValidator)
                        .requestMatchers("/mcp", "/mcp/**", "/api/internal/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // Client
                        .requestMatchers(HttpMethod.POST, "/api/credits").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/api/credits/mine").hasRole("CLIENT")
                        .requestMatchers("/api/telegram/**").hasRole("CLIENT")
                        // Conseiller
                        .requestMatchers(HttpMethod.GET, "/api/credits/dashboard").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.GET, "/api/credits").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.POST, "/api/credits/*/accept").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.POST, "/api/credits/*/refuse").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.POST, "/api/credits/*/replay-decision").hasRole("CONSEILLER")
                        // Detail d'une demande : le controle proprietaire / conseiller est fait dans le service
                        .requestMatchers(HttpMethod.GET, "/api/credits/*").authenticated()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter())));
        return http.build();
    }

    /** Transforme les roles Keycloak (realm_access.roles) en autorites ROLE_xxx. */
    @Bean
    public JwtAuthenticationConverter jwtConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>();
            Collection<String> roles = CurrentUser.roles(jwt);
            for (String role : roles) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
            }
            return authorities;
        });
        return converter;
    }
}
