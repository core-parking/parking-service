package es.parkingmanager.parking.application.auth

import es.parkingmanager.parking.application.auth.port.input.LoginCommand
import es.parkingmanager.parking.application.auth.port.output.CredentialsVerifier
import es.parkingmanager.parking.application.auth.port.output.TokenIssuer
import org.junit.jupiter.api.Disabled
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

/** El caso de uso se prueba sin Spring: basta con implementaciones falsas de los puertos de salida. */
@Disabled("TODO 1: quitar esta anotación al implementar LoginService")
class LoginServiceTest {

    private val operator = AuthenticatedOperator("operador")
    private val token = AccessToken("token", Instant.parse("2030-01-01T00:00:00Z"))
    private val issuedFor = mutableListOf<AuthenticatedOperator>()

    private val service = LoginService(
        credentialsVerifier = object : CredentialsVerifier {
            override fun verify(username: String, password: String) =
                operator.takeIf { username == "operador" && password == "correcta" }
        },
        tokenIssuer = object : TokenIssuer {
            override fun issue(operator: AuthenticatedOperator): AccessToken {
                issuedFor += operator
                return token
            }
        },
    )

    @Test
    fun `con credenciales correctas devuelve el token emitido para el operador`() {
        assertSame(token, service.login(LoginCommand("operador", "correcta")))
        assertEquals(listOf(operator), issuedFor)
    }

    @Test
    fun `con credenciales incorrectas falla sin emitir ningún token`() {
        assertFailsWith<InvalidCredentialsException> {
            service.login(LoginCommand("operador", "incorrecta"))
        }
        assertEquals(emptyList(), issuedFor)
    }
}
