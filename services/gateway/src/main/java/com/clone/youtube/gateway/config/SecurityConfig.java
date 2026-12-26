package com.clone.youtube.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@EnableWebSecurity
@Configuration
public class SecurityConfig {
    @Value("${application.keycloak_login_redirect_url}")
    private String loginRedirectUrl;

    @Value("${application.keycloak_logout_redirect_url}")
    private String logoutRedirectUrl;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ClientRegistrationRepository clientRegistrationRepository
    ) {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorize ->
                        authorize
                                .requestMatchers("/eureka/**", "/api/**").permitAll()
                                .anyRequest().authenticated()
                )
                .oauth2Login(oauth2 -> oauth2
                        .defaultSuccessUrl(loginRedirectUrl)
                )
                .logout(logout -> logout
                        .deleteCookies("SESSION")
                        .invalidateHttpSession(true)
                        .logoutSuccessHandler(logoutSuccessHandler(clientRegistrationRepository))
                )
                // return 401 UNAUTHORIZED instead of 302 redirect to keycloak for /api/** requests without a session
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(UNAUTHORIZED),
                                PathPatternRequestMatcher.pathPattern("/api/**")
                        ));

        return http.build();
    }

    // store OAuth2 access/refresh tokens in HttpSession (Spring Session persists HttpSession in Redis)
    @Bean
    public OAuth2AuthorizedClientRepository oAuth2AuthorizedClientRepository() {
        return new HttpSessionOAuth2AuthorizedClientRepository();
    }

    // logout user from keycloak (redirect to keycloak's logout endpoint to destroy keycloak session,
    // then redirect back to post logout URL
    private LogoutSuccessHandler logoutSuccessHandler(
            ClientRegistrationRepository clientRegistrationRepository
    ) {
        OidcClientInitiatedLogoutSuccessHandler oidcLogoutSuccessHandler = new OidcClientInitiatedLogoutSuccessHandler(
                clientRegistrationRepository
        );

        oidcLogoutSuccessHandler.setPostLogoutRedirectUri(logoutRedirectUrl);
        oidcLogoutSuccessHandler.setRedirectStrategy((request, response, url) -> {
            String accept = request.getHeader("Accept");
            if (accept != null && accept.startsWith("application/json")) {
                response.setStatus(OK.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"logoutUrl\": \"" + url + "\"}");
            } else {
                response.sendRedirect(url);
            }
        });

        return oidcLogoutSuccessHandler;
    }
}
