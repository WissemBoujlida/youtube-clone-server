package com.clone.youtube.gateway;

import com.clone.youtube.gateway.dto.User;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.text.ParseException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class UserController {
    @GetMapping("/me")
    public User getCurrentUser(
            @AuthenticationPrincipal OidcUser user,
            @RegisteredOAuth2AuthorizedClient OAuth2AuthorizedClient authorizedClient
    ) {
        List<String> roles = extractRealmRoles(authorizedClient);

        return new User(
                user.getSubject(),
                user.getPreferredUsername(),
                user.getEmail(),
                user.getGivenName(),
                user.getFamilyName(),
                user.getPicture(),
                roles
        );

    }

    private List<String> extractRealmRoles(
            OAuth2AuthorizedClient authorizedClient
    ) {
        if (authorizedClient == null) {
            return List.of();
        }

        try {
            SignedJWT accessToken = SignedJWT.parse(authorizedClient.getAccessToken().getTokenValue());

            Map<String, Object> realmAccess = accessToken
                    .getJWTClaimsSet()
                    .getJSONObjectClaim("realm_access");

            if (realmAccess != null && realmAccess.get("roles") instanceof List<?> roles) {
                return roles.stream().map(String::valueOf).toList();
            }
        } catch (ParseException ignored) {

        }

        return List.of();
    }
}
