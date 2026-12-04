package es.parkingmanager.parking.infrastructure.security

import es.parkingmanager.parking.application.auth.AuthenticatedOperator
import es.parkingmanager.parking.application.auth.port.output.CredentialsVerifier
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.stereotype.Component

/** Implementa [CredentialsVerifier] con Spring Security. */
@Component
class SpringCredentialsVerifier(
    private val authenticationManager: AuthenticationManager,
) : CredentialsVerifier {

    /**
     * Pasos:
     * 1. Crear la petición con `UsernamePasswordAuthenticationToken.unauthenticated(...)`.
     * 2. Pasarla a `authenticationManager.authenticate(...)`, que busca el usuario y compara el hash.
     *    No hay que comparar contraseñas a mano.
     * 3. Si va bien, devolver un [AuthenticatedOperator] con el `name` del resultado.
     * 4. Si lanza `BadCredentialsException`, devolver `null`. También la lanza si el usuario no
     *    existe. No hay que capturar `Exception`: ocultaría fallos internos como si fueran
     *    contraseñas incorrectas.
     */
    override fun verify(username: String, password: String): AuthenticatedOperator? =
        TODO("TODO 2: comprobar las credenciales con AuthenticationManager")
}
