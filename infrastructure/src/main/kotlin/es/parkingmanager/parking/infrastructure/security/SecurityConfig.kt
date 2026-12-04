package es.parkingmanager.parking.infrastructure.security

import jakarta.servlet.DispatcherType
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.provisioning.InMemoryUserDetailsManager
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.util.matcher.DispatcherTypeRequestMatcher

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SecurityProperties::class)
class SecurityConfig {

    /** Reglas que se aplican a cada petición antes de llegar a los controladores. */
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http {
            // CSRF protege credenciales que el navegador envía solo (cookies). Aquí el cliente
            // añade el token a mano en Authorization. Si se pasara a cookies, habría que activarlo.
            csrf { disable() }

            // Sin sesión en el servidor: cada petición se autentica con su propio token.
            sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }

            // Se aplica la primera regla que coincide, así que el orden importa.
            authorizeHttpRequests {
                // Sin esta regla, la redirección interna a /error convertiría los 500 en 401.
                authorize(DispatcherTypeRequestMatcher(DispatcherType.ERROR), permitAll)
                authorize(HttpMethod.POST, "/auth/login", permitAll)
                authorize(HttpMethod.GET, "/actuator/health", permitAll)
                // Todo lo demás queda protegido, también los endpoints que se añadan después.
                authorize(anyRequest, authenticated)
            }

            // Añade BearerTokenAuthenticationFilter, que valida los tokens con el bean JwtDecoder.
            oauth2ResourceServer { jwt { } }
        }
        return http.build()
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    /**
     * Único operador, definido por configuración: la gestión de usuarios queda fuera del MVP.
     * Para guardarlos en base de datos, bastaría con sustituir este bean.
     */
    @Bean
    fun userDetailsService(properties: SecurityProperties): UserDetailsService =
        InMemoryUserDetailsManager(
            User.withUsername(properties.operator.username)
                .password(properties.operator.passwordHash)
                .authorities(emptyList())
                .build(),
        )

    /** Comprueba usuario y contraseña. Solo se usa en el login, no al validar tokens. */
    @Bean
    fun authenticationManager(
        userDetailsService: UserDetailsService,
        passwordEncoder: PasswordEncoder,
    ): AuthenticationManager =
        ProviderManager(
            DaoAuthenticationProvider(userDetailsService).apply { setPasswordEncoder(passwordEncoder) },
        )
}
