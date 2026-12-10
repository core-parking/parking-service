package es.parkingmanager.parking.application.auth

import es.parkingmanager.parking.application.auth.port.input.LoginCommand
import es.parkingmanager.parking.application.auth.port.input.LoginUseCase
import es.parkingmanager.parking.application.auth.port.output.CredentialsVerifier
import es.parkingmanager.parking.application.auth.port.output.TokenIssuer

/**
 * Coordina el login. No lleva `@Service` porque este módulo no depende de Spring:
 * el bean se crea en `AuthConfiguration`, en el módulo `bootstrap`.
 */
class LoginService(
    private val credentialsVerifier: CredentialsVerifier,
    private val tokenIssuer: TokenIssuer,
) : LoginUseCase {

    /**
     * Pasos:
     * 1. Comprobar las credenciales con [credentialsVerifier].
     * 2. Si devuelve `null`, lanzar [InvalidCredentialsException] sin llegar a emitir un token.
     * 3. Si devuelve un operador, emitir su token con [tokenIssuer] y devolverlo.
     *
     * Comprobación: `LoginServiceTest`.
     */
    override fun login(command: LoginCommand): AccessToken =
        TODO("TODO 1: coordinar la comprobación de credenciales y la emisión del token")
}
