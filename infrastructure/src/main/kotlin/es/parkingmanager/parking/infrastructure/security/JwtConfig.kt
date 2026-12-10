package es.parkingmanager.parking.infrastructure.security

import com.nimbusds.jose.jwk.source.ImmutableSecret
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/** El encoder firma y el decoder valida. Con HS256, ambos comparten la misma clave. */
@Configuration(proxyBeanMethods = false)
class JwtConfig {

    @Bean
    fun jwtSecretKey(properties: SecurityProperties): SecretKey =
        SecretKeySpec(properties.jwt.secretBytes, "HmacSHA256")

    @Bean
    fun jwtEncoder(jwtSecretKey: SecretKey): JwtEncoder =
        NimbusJwtEncoder(ImmutableSecret(jwtSecretKey))

    /**
     * Ya comprueba la firma, el algoritmo y las fechas (`exp` y `nbf`), pero acepta cualquier emisor.
     *
     * TODO 4: exigir que `iss` sea `properties.jwt.issuer`.
     * - Pista: `JwtValidators.createDefaultWithIssuer(...)` y `decoder.setJwtValidator(...)`.
     * - `setJwtValidator` sustituye a los validadores actuales. `createDefaultWithIssuer` mantiene
     *   la comprobación de fechas; un `JwtIssuerValidator` por sí solo la eliminaría.
     *
     * Comprobación: `AuthenticationFlowTests`, test del token con otro emisor.
     */
    @Bean
    fun jwtDecoder(jwtSecretKey: SecretKey, properties: SecurityProperties): JwtDecoder {
        val decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
            .macAlgorithm(MacAlgorithm.HS256)
            .build()
        return decoder
    }
}
