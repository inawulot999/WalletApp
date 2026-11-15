package com.inawulot.wallet.security;

import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

import java.util.Map;

public final class SocialProviderRegistry implements ClientRegistrationRepository {
    private final Map<String, ClientRegistration> registrations;

    public SocialProviderRegistry(Map<String, ClientRegistration> registrations) {
        this.registrations = Map.copyOf(registrations);
    }

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        return registrations.get(registrationId);
    }

    public boolean enabled(String registrationId) {
        return registrations.containsKey(registrationId);
    }
}
