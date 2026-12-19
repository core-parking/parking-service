package es.parkingmanager.parking.infrastructure.security

import es.parkingmanager.parking.application.auth.AuthenticatedOperator
import es.parkingmanager.parking.application.auth.port.output.CredentialsVerifier
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.stereotype.Component

/** Implementa [CredentialsVerifier] con Spring Security. */
@Component
class SpringCredentialsVerifier(
    private val authenticationManager: AuthenticationManager,
) : CredentialsVerifier {

    /**
     * Verifica las credenciales mediante Spring Security.
     *
     * Devuelve el operador autenticado o null
     */
    override fun verify(username: String, password: String): AuthenticatedOperator? =
        try {
            val authRequest =
                UsernamePasswordAuthenticationToken.unauthenticated(username, password)
            val auth = authenticationManager.authenticate(authRequest)
            AuthenticatedOperator(auth.name)

        } catch (_: BadCredentialsException) {
            null
        }

}
