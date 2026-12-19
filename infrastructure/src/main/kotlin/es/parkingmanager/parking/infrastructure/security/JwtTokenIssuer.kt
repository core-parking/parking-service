package es.parkingmanager.parking.infrastructure.security

import es.parkingmanager.parking.application.auth.AccessToken
import es.parkingmanager.parking.application.auth.AuthenticatedOperator
import es.parkingmanager.parking.application.auth.port.output.TokenIssuer
import java.time.Clock
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Component

/** Implementa [TokenIssuer] con un JWT firmado. */
@Component
class JwtTokenIssuer(
    private val jwtEncoder: JwtEncoder,
    private val properties: SecurityProperties,
    private val clock: Clock,
) : TokenIssuer {

    /**
     * Genera un JWT firmado mediante HS256 para el operador autenticado.
     */
    override fun issue(operator: AuthenticatedOperator): AccessToken {
        val issued = clock.instant()
        val expired = issued.plus(properties.jwt.ttl)
        val claims =
            JwtClaimsSet.builder()
                .issuer(properties.jwt.issuer)
                .subject(operator.username)
                .issuedAt(issued)
                .expiresAt(expired)
                .build()
        val headers = JwsHeader.with(MacAlgorithm.HS256).build()
        val jwt = jwtEncoder.encode(JwtEncoderParameters.from(headers, claims))
        return AccessToken(jwt.tokenValue, expired)
    }
}
