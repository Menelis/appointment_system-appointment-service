package co.appointment.service;

import co.appointment.shared.record.KeycloakUserSummary;
import co.appointment.shared.web.client.KeycloakAdminClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KeycloakAdminService {

    private final KeycloakAdminClient keycloakAdminClient;

    public KeycloakUserSummary getUserInfo(final String userId) {
        ResponseEntity<KeycloakUserSummary> responseEntity = keycloakAdminClient.getUserInfo(userId);
        if (responseEntity.getStatusCode().is2xxSuccessful() && responseEntity.hasBody()) {
            return responseEntity.getBody();
        }
        throw new RuntimeException("No User found with id=[%s]".formatted(userId));
    }
}
