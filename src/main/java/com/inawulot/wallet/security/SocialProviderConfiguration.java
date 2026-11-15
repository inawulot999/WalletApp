package com.inawulot.wallet.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class SocialProviderConfiguration {
    @Bean
    SocialProviderRegistry socialProviderRegistry(
            @Value("${app.oauth.redirect-base-url:http://localhost:8080}") String redirectBaseUrl,
            @Value("${app.oauth.google.client-id:}") String googleClientId,
            @Value("${app.oauth.google.client-secret:}") String googleClientSecret,
            @Value("${app.oauth.apple.client-id:}") String appleClientId,
            @Value("${app.oauth.apple.client-secret:}") String appleClientSecret
    ) {
        Map<String, ClientRegistration> registrations = new HashMap<>();
        String callback = redirectBaseUrl.replaceAll("/$", "") + "/login/oauth2/code/{registrationId}";
        if (hasText(googleClientId) && hasText(googleClientSecret)) {
            registrations.put("google", googleRegistration(googleClientId, googleClientSecret, callback));
        }
        if (hasText(appleClientId) && hasText(appleClientSecret)) {
            registrations.put("apple", appleRegistration(appleClientId, appleClientSecret, callback));
        }
        return new SocialProviderRegistry(registrations);
    }

    private ClientRegistration googleRegistration(String clientId, String clientSecret, String callback) {
        return ClientRegistration.withRegistrationId("google")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(callback)
                .scope(OidcScopes.OPENID, OidcScopes.PROFILE, OidcScopes.EMAIL)
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .tokenUri("https://oauth2.googleapis.com/token")
                .jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
                .userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
                .userNameAttributeName("sub")
                .issuerUri("https://accounts.google.com")
                .clientName("Google")
                .build();
    }

    private ClientRegistration appleRegistration(String clientId, String clientSecret, String callback) {
        return ClientRegistration.withRegistrationId("apple")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(callback)
                .scope(OidcScopes.OPENID, "name", OidcScopes.EMAIL)
                .authorizationUri("https://appleid.apple.com/auth/authorize")
                .tokenUri("https://appleid.apple.com/auth/token")
                .jwkSetUri("https://appleid.apple.com/auth/keys")
                .userInfoUri("")
                .userNameAttributeName("sub")
                .issuerUri("https://appleid.apple.com")
                .clientName("Apple")
                .build();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
