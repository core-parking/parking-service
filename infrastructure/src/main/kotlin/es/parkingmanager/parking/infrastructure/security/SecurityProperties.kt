package es.parkingmanager.parking.infrastructure.security

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration
import java.util.Base64

/**
 * Configuración `parking.security.*` de `application.yaml`.
 *
 * Los valores se comprueban al arrancar: si falta un secreto, el servicio no arranca.
 * No son `data class` a propósito: su toString() escribiría los secretos en los logs.
 */
@ConfigurationProperties("parking.security")
class SecurityProperties(val jwt: Jwt, val operator: Operator) {

    class Jwt(secret: String, val issuer: String, val ttl: Duration) {

        val secretBytes: ByteArray = runCatching { Base64.getDecoder().decode(secret) }
            .getOrElse { throw IllegalArgumentException("JWT_SECRET no está definido o no es Base64 válido") }

        init {
            require(secretBytes.size >= 32) { "JWT_SECRET debe tener al menos 32 bytes (256 bits) para HS256" }
            require(issuer.isNotBlank()) { "parking.security.jwt.issuer no puede estar vacío" }
            require(ttl.isPositive) { "parking.security.jwt.ttl debe ser positivo" }
        }
    }

    class Operator(val username: String, val passwordHash: String) {

        init {
            require(username.isNotBlank()) { "OPERATOR_USERNAME no puede estar vacío" }
            require(BCRYPT_HASH.matches(passwordHash)) {
                "OPERATOR_PASSWORD_HASH no está definido o no es un hash BCrypt"
            }
        }
    }

    private companion object {
        val BCRYPT_HASH = Regex("""\$2[aby]\$\d{2}\$[./A-Za-z0-9]{53}""")
    }
}
