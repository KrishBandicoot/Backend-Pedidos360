package cl.pedidos360.microservicio_kafka_admin.config;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Validador de Audience (Zero Trust).
 * Acepta el token solo si su claim 'aud' contiene alguna de las audiencias permitidas.
 * Las audiencias se configuran en application.yml / variables de entorno
 * (azure.audience y azure.additional-audiences), no estan quemadas en el codigo.
 */
public class AudienceValidator implements OAuth2TokenValidator<Jwt> {

    private final Set<String> allowedAudiences;
    private final OAuth2Error error = new OAuth2Error(
        "invalid_token",
        "El token no contiene una audiencia (aud) permitida para este microservicio.",
        null
    );

    public AudienceValidator(Collection<String> allowedAudiences) {
        this.allowedAudiences = allowedAudiences.stream()
            .filter(a -> a != null && !a.isBlank())
            .map(a -> a.trim().toLowerCase())
            .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (jwt.getAudience() != null && jwt.getAudience().stream()
                .anyMatch(a -> a != null && allowedAudiences.contains(a.trim().toLowerCase()))) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(error);
    }
}
