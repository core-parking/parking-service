package es.parkingmanager.parking.config

import es.parkingmanager.parking.application.auth.LoginService
import es.parkingmanager.parking.application.auth.port.input.LoginUseCase
import es.parkingmanager.parking.application.auth.port.output.CredentialsVerifier
import es.parkingmanager.parking.application.auth.port.output.TokenIssuer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

/** Conecta el caso de uso, que no conoce Spring, con los adaptadores de `infrastructure`. */
@Configuration(proxyBeanMethods = false)
class AuthConfiguration {

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun loginUseCase(credentialsVerifier: CredentialsVerifier, tokenIssuer: TokenIssuer): LoginUseCase =
        LoginService(credentialsVerifier, tokenIssuer)
}
