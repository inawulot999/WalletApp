package com.inawulot.wallet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import com.inawulot.wallet.service.SocialLoginService;
import com.inawulot.wallet.repository.SocialLoginIdentityRepository;
import com.inawulot.wallet.repository.WalletUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.mockito.ArgumentCaptor;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {"app.mail.enabled=true", "app.mail.from=wallet@example.com"})
class WalletMvpApplicationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired SocialLoginService socialLoginService;
    @Autowired SocialLoginIdentityRepository socialIdentities;
    @Autowired WalletUserRepository walletUsers;
    @MockBean JavaMailSender mailSender;

    @Test
    @Transactional
    void verifiedSocialIdentitiesLinkByProviderSubjectAndCodesCanOnlyBeExchangedOnce() {
        long usersBefore = walletUsers.count();
        long identitiesBefore = socialIdentities.count();
        OidcUser googleUser = oidcUser("google-subject-1", "social@example.com", "true", "Social User");
        String firstCode = socialLoginService.createLoginCode("google", googleUser);
        var session = socialLoginService.exchangeLoginCode(firstCode);

        assertThat(session.accessToken()).isNotBlank();
        assertThat(walletUsers.findByEmail("social@example.com")).isPresent();
        assertThatThrownBy(() -> socialLoginService.exchangeLoginCode(firstCode))
                .isInstanceOf(RuntimeException.class);

        OidcUser appleUser = oidcUser("apple-subject-1", "social@example.com", "true", "Social User");
        String secondCode = socialLoginService.createLoginCode("apple", appleUser);
        assertThat(socialLoginService.exchangeLoginCode(secondCode).user().id())
                .isEqualTo(session.user().id());
        assertThat(socialIdentities.count()).isEqualTo(identitiesBefore + 2);
        assertThat(walletUsers.count()).isEqualTo(usersBefore + 1);

        OidcUser unverifiedUser = oidcUser("google-subject-2", "unverified@example.com", "false", "Unverified");
        assertThatThrownBy(() -> socialLoginService.createLoginCode("google", unverifiedUser))
                .isInstanceOf(RuntimeException.class);
    }

    private OidcUser oidcUser(String subject, String email, String emailVerified, String name) {
        OidcUser principal = mock(OidcUser.class);
        when(principal.getSubject()).thenReturn(subject);
        when(principal.getEmail()).thenReturn(email);
        when(principal.getFullName()).thenReturn(name);
        when(principal.getClaims()).thenReturn(java.util.Map.of(
                "sub", subject,
                "email", email,
                "email_verified", emailVerified,
                "name", name
        ));
        return principal;
    }

    @Test
    void registersLogsInAndProtectsWalletResources() throws Exception {
        mockMvc.perform(get("/api/v1/auth/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.google").value(false))
                .andExpect(jsonPath("$.apple").value(false));

        mockMvc.perform(post("/api/v1/auth/social/exchange")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"not-a-valid-one-time-code\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("online"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Amara Okafor\",\"email\":\"amara@example.com\",\"phoneNumber\":\"+2348012345678\",\"country\":\"NG\",\"password\":\"correct-horse-battery\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.verificationRequired").value("true"));
        ArgumentCaptor<SimpleMailMessage> verificationMail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(verificationMail.capture());
        String verificationCode = verificationMail.getValue().getText().replaceAll("(?s).*code is:\\s*([0-9]{6}).*", "$1");
        String verified = mockMvc.perform(post("/api/v1/auth/email-verification/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("email", "amara@example.com", "code", verificationCode))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        JsonNode response = objectMapper.readTree(verified);
        String token = response.get("accessToken").asText();
        String userId = response.get("user").get("id").asText();

        mockMvc.perform(get("/api/v1/wallet/balance").param("userId", userId))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/wallet/balance").param("userId", userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").value(userId));
        mockMvc.perform(get("/api/v1/wallet/balance").param("userId", java.util.UUID.randomUUID().toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/transactions/history").param("userId", java.util.UUID.randomUUID().toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"amara@example.com\",\"password\":\"correct-horse-battery\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty());

        mockMvc.perform(post("/api/users/{userId}/kyc/approve", userId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("KYC approval is performed by a compliance reviewer"));
    }
}
