package es.parkingmanager.parking

import com.nimbusds.jose.jwk.source.ImmutableSecret
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.*
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import tools.jackson.databind.ObjectMapper
import java.time.Duration
import java.time.Instant
import javax.crypto.spec.SecretKeySpec
import kotlin.test.assertEquals

/**
 * Recorre el flujo completo con la aplicación y los filtros de seguridad reales.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationFlowTests {

    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var jwtEncoder: JwtEncoder

    @Autowired private lateinit var objectMapper: ObjectMapper

    @Nested
    @DisplayName("Access control tests")
    inner class AccessControlTests {
        @Test
        fun `health es público`() {
            mockMvc.get("/actuator/health").andExpect { status { isOk() } }
        }

        @Test
        fun `sin token se rechaza cualquier ruta no pública`() {
            mockMvc.get("/auth/me").andExpect { status { isUnauthorized() } }
            mockMvc.get("/ruta-sin-regla-propia").andExpect { status { isUnauthorized() } }
        }
    }

    @Nested
    @DisplayName("Authentication Flow Test")
    inner class LoginTests {

        @Test
        fun `un login sin contraseña es una petición mal formada`() {
            mockMvc
                .post("/auth/login") {
                    contentType = MediaType.APPLICATION_JSON
                    content = """{"username":"operador"}"""
                }
                .andExpect { status { isBadRequest() } }
        }

        @Test
        fun `el token obtenido en el login da acceso a un endpoint protegido`() {
            val body =
                login("operador", "clave-de-test")
                    .andExpect {
                        status { isOk() }
                        jsonPath("$.tokenType") { value("Bearer") }
                        jsonPath("$.expiresAt") { exists() }
                    }
                    .andReturn()
                    .response
                    .contentAsString
            val token = objectMapper.readTree(body).get("accessToken").asString()

            getMe(token).andExpect {
                status { isOk() }
                jsonPath("$.username") { value("operador") }
            }
        }

        @Test
        fun `contraseña incorrecta y usuario inexistente dan la misma respuesta`() {
            val wrongPassword =
                login("operador", "incorrecta")
                    .andExpect { status { isUnauthorized() } }
                    .andReturn()
                    .response
                    .contentAsString
            val unknownUser =
                login("no-existe", "clave-de-test")
                    .andExpect { status { isUnauthorized() } }
                    .andReturn()
                    .response
                    .contentAsString

            assertEquals(wrongPassword, unknownUser)
        }
    }

    @Nested
    @DisplayName("JWT Validation")
    inner class JwtValidationTests {

        @Test
        fun `un token válido da acceso e identifica al operador`() {
            getMe(createToken()).andExpect {
                status { isOk() }
                jsonPath("$.username") { value("operador") }
            }
        }

        @Test
        fun `se rechaza un token mal formado`() {
            getMe("esto-no-es-un-jwt").andExpect { status { isUnauthorized() } }
        }

        @Test
        fun `se rechaza un token firmado con otra clave`() {
            val otherKey = SecretKeySpec(ByteArray(32) { 1 }, "HmacSHA256")
            val otherEncoder = NimbusJwtEncoder(ImmutableSecret(otherKey))

            getMe(createToken(encoder = otherEncoder)).andExpect { status { isUnauthorized() } }
        }

        @Test
        fun `se rechaza un token caducado`() {
            // Spring admite 60 segundos de desfase entre relojes, así que debe haber caducado
            // antes.
            val expired = createToken(expiresAt = Instant.now().minus(Duration.ofMinutes(5)))

            getMe(expired).andExpect { status { isUnauthorized() } }
        }

        @Test
        fun `se rechaza un token con otro emisor`() {
            getMe(createToken(issuer = "otro-servicio")).andExpect { status { isUnauthorized() } }
        }
    }

    private fun login(username: String, password: String) =
        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content =
                objectMapper.writeValueAsString(
                    mapOf("username" to username, "password" to password),
                )
        }

    private fun getMe(token: String) =
        mockMvc.get("/auth/me") {
            headers { setBearerAuth(token) }
        }

    /** Crea tokens a medida, también no válidos, sin pasar por el login. */
    private fun createToken(
        encoder: JwtEncoder = jwtEncoder,
        issuer: String = "parking-service",
        expiresAt: Instant = Instant.now().plus(Duration.ofMinutes(5)),
    ): String {
        val claims =
            JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("operador")
                .issuedAt(expiresAt.minus(Duration.ofMinutes(10)))
                .expiresAt(expiresAt)
                .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).build()
        return encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
    }
}
