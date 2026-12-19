package es.parkingmanager.parking.application.auth

import es.parkingmanager.parking.application.auth.port.input.LoginCommand
import es.parkingmanager.parking.application.auth.port.input.LoginUseCase
import es.parkingmanager.parking.application.auth.port.output.CredentialsVerifier
import es.parkingmanager.parking.application.auth.port.output.TokenIssuer

/**
 * Coordina el login. No lleva `@Service` porque este módulo no depende de Spring: el bean se crea
 * en `AuthConfiguration`, en el módulo `bootstrap`.
 */
class LoginService(
    private val credentialsVerifier: CredentialsVerifier,
    private val tokenIssuer: TokenIssuer,
) : LoginUseCase {

    /**
     * Genera un token para el operador autenticado.
     *
     * @return [AccessToken] con el token y su fecha de expiración.
     * @throws InvalidCredentialsException si las credenciales son incorrectas.
     */
    override fun login(command: LoginCommand): AccessToken =
        tokenIssuer.issue(
            credentialsVerifier.verify(command.username, command.password)
                ?: throw InvalidCredentialsException(),
        )
}
