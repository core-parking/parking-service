package es.parkingmanager.parking.infrastructure.security

import es.parkingmanager.parking.application.auth.AccessToken
import es.parkingmanager.parking.application.auth.AuthenticatedOperator
import es.parkingmanager.parking.application.auth.port.output.TokenIssuer
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.stereotype.Component
import java.time.Clock

/** Implementa [TokenIssuer] con un JWT firmado. */
@Component
class JwtTokenIssuer(
    private val jwtEncoder: JwtEncoder,
    private val properties: SecurityProperties,
    private val clock: Clock,
) : TokenIssuer {

    /**
     * Pasos:
     * 1. Obtener el instante actual con `clock.instant()` y sumarle `properties.jwt.ttl`.
     * 2. Crear los claims con `JwtClaimsSet.builder()`: `issuer`, `subject` (el usuario),
     *    `issuedAt` y `expiresAt`. Nada de datos sensibles: un JWT va firmado, no cifrado.
     * 3. Crear la cabecera con `JwsHeader.with(MacAlgorithm.HS256).build()`. Si se omite, el
     *    encoder usa RS256 y falla, porque la clave es simétrica.
     * 4. Firmar con `jwtEncoder.encode(JwtEncoderParameters.from(cabecera, claims))`.
     * 5. Devolver un [AccessToken] con `tokenValue` y la fecha de expiración.
     */
    override fun issue(operator: AuthenticatedOperator): AccessToken =
        TODO("TODO 3: generar y firmar el JWT")
}
