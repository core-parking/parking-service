package es.parkingmanager.parking.application.auth.port.input

import es.parkingmanager.parking.application.auth.AccessToken

/** Puerto de entrada: lo invoca el adaptador web y lo implementa `LoginService`. */
interface LoginUseCase {

    /** @throws es.parkingmanager.parking.application.auth.InvalidCredentialsException si no son válidas. */
    fun login(command: LoginCommand): AccessToken
}

// No es `data class` a propósito: su toString() escribiría la contraseña en los logs.
class LoginCommand(val username: String, val password: String)
