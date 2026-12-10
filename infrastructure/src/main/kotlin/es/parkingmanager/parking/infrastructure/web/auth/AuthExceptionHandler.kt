package es.parkingmanager.parking.infrastructure.web.auth

import es.parkingmanager.parking.application.auth.InvalidCredentialsException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * Traduce a HTTP los errores del login.
 * Los tokens ausentes o no válidos no pasan por aquí: los rechaza antes la cadena de filtros.
 */
@RestControllerAdvice
class AuthExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException::class)
    fun handleInvalidCredentials(): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Credenciales no válidas")
}
