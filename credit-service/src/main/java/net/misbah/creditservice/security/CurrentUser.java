package net.misbah.creditservice.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Identite verifiee, extraite du token Keycloak (jamais du corps de la requete). */
public record CurrentUser(String id, String username, String displayName, boolean advisor) {

    public static CurrentUser from(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        String name = jwt.getClaimAsString("name");
        String display = (name != null && !name.isBlank()) ? name : username;
        return new CurrentUser(jwt.getSubject(), username, display, roles(jwt).contains("CONSEILLER"));
    }

    @SuppressWarnings("unchecked")
    public static Collection<String> roles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess == null || realmAccess.get("roles") == null) {
            return List.of();
        }
        return (Collection<String>) realmAccess.get("roles");
    }
}
