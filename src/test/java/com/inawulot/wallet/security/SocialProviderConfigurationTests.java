package com.inawulot.wallet.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class SocialProviderConfigurationTests {
    @Test
    void createsGoogleAndAppleRegistrationsWithExpectedCallbacks() {
        SocialProviderRegistry providers = new SocialProviderConfiguration().socialProviderRegistry(
                "https://wallet.example.com/", "google-client", "google-secret", "apple-service", "apple-secret");

        assertThat(providers.enabled("google")).isTrue();
        assertThat(providers.enabled("apple")).isTrue();
        assertThat(providers.findByRegistrationId("google").getRedirectUri())
                .isEqualTo("https://wallet.example.com/login/oauth2/code/{registrationId}");
        assertThat(providers.findByRegistrationId("apple").getClientAuthenticationMethod().getValue())
                .isEqualTo("client_secret_post");
    }

    @Test
    void appleAuthorizationRequestsUseRequiredFormPostResponseMode() {
        SocialProviderRegistry providers = new SocialProviderConfiguration().socialProviderRegistry(
                "https://wallet.example.com", "google-client", "google-secret", "apple-service", "apple-secret");
        AppleAuthorizationRequestResolver resolver = new AppleAuthorizationRequestResolver(providers);

        var appleRequest = resolver.resolve(new MockHttpServletRequest("GET", "/oauth2/authorization/apple"), "apple");
        var googleRequest = resolver.resolve(new MockHttpServletRequest("GET", "/oauth2/authorization/google"), "google");

        assertThat(appleRequest.getAdditionalParameters()).containsEntry("response_mode", "form_post");
        assertThat(googleRequest.getAdditionalParameters()).doesNotContainKey("response_mode");
    }
}
