package es.parkingmanager.parking.infrastructure.security

import com.nimbusds.jose.jwk.source.ImmutableSecret
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder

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
     * Configura el decoder JWT para verificar la firma HS256, la validez temporal y el emisor
     * configurado.
     */
    @Bean
    fun jwtDecoder(jwtSecretKey: SecretKey, properties: SecurityProperties): JwtDecoder {
        val decoder =
            NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build()
        val issueValidator = JwtValidators.createDefaultWithIssuer(properties.jwt.issuer)
        decoder.setJwtValidator(issueValidator)
        return decoder
    }
}
