package com.practicum.transfer;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;

import java.time.Instant;

@TestConfiguration
public class TestOAuth2Config {
    private static final String REGISTRATION_ID = "transfer-service";
    private static final String TEST_TOKEN = "test-token";

    @Bean
    @Primary
    public ClientRegistrationRepository clientRegistrationRepository() {
        ClientRegistration registration = ClientRegistration
                .withRegistrationId("transfer-service") // ← изменено
                .clientId("transfer-client")
                .clientSecret("test-secret")
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .authorizationUri("http://localhost/dummy-auth")
                .tokenUri("http://localhost/dummy-token")
                .build();
        return new InMemoryClientRegistrationRepository(registration);
    }

    @Bean
    @Primary
    public OAuth2AuthorizedClientManager testAuthorizedClientManager(
            ClientRegistrationRepository clientRegistrationRepository) {

        return authorizeRequest -> {
            String registrationId = authorizeRequest.getClientRegistrationId() != null
                    ? authorizeRequest.getClientRegistrationId()
                    : REGISTRATION_ID;

            ClientRegistration registration =
                    clientRegistrationRepository.findByRegistrationId(registrationId);
            if (registration == null) {
                registration = clientRegistrationRepository.findByRegistrationId(REGISTRATION_ID);
            }

            OAuth2AccessToken accessToken = new OAuth2AccessToken(
                    OAuth2AccessToken.TokenType.BEARER,
                    TEST_TOKEN,
                    Instant.now(),
                    Instant.now().plusSeconds(3600)
            );

            return new OAuth2AuthorizedClient(
                    registration,
                    "test-user",
                    accessToken
            );
        };
    }
}
