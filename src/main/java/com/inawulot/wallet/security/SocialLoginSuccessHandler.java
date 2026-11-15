package com.inawulot.wallet.security;

import com.inawulot.wallet.service.SocialLoginService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class SocialLoginSuccessHandler implements AuthenticationSuccessHandler {
    private final SocialLoginService socialLogins;
    private final String frontendBaseUrl;

    public SocialLoginSuccessHandler(SocialLoginService socialLogins,
                                     @Value("${app.frontend.base-url}") String frontendBaseUrl) {
        this.socialLogins = socialLogins;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/$", "");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        try {
            OAuth2AuthenticationToken oauth = (OAuth2AuthenticationToken) authentication;
            OidcUser principal = (OidcUser) oauth.getPrincipal();
            String code = socialLogins.createLoginCode(oauth.getAuthorizedClientRegistrationId(), principal);
            var session = request.getSession(false);
            if (session != null) session.invalidate();
            response.sendRedirect(frontendBaseUrl + "/#social_code=" + URLEncoder.encode(code, StandardCharsets.UTF_8));
        } catch (RuntimeException exception) {
            response.sendRedirect(frontendBaseUrl + "/#social_error=signin_failed");
        }
    }
}
