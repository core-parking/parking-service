package es.parkingmanager.parking.infrastructure.web.auth

import es.parkingmanager.parking.application.auth.port.input.LoginCommand
import es.parkingmanager.parking.application.auth.port.input.LoginUseCase
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/** Solo traduce entre HTTP y el caso de uso. Aquí no se validan contraseñas ni tokens. */
@RestController
@RequestMapping("/auth")
class AuthController(private val loginUseCase: LoginUseCase) {

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): TokenResponse {
        val token = loginUseCase.login(LoginCommand(request.username, request.password))
        return TokenResponse(accessToken = token.value, expiresAt = token.expiresAt)
    }

    /** Endpoint protegido para probar el flujo. Si se ejecuta, Spring ya ha validado el token. */
    @GetMapping("/me")
    fun me(authentication: Authentication): MeResponse = MeResponse(username = authentication.name)
}

// LoginRequest y TokenResponse no son `data class` para no exponer secretos con toString().
class LoginRequest(val username: String, val password: String)

class TokenResponse(val accessToken: String, val expiresAt: Instant, val tokenType: String = "Bearer")

data class MeResponse(val username: String)
