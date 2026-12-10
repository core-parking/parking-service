# Autenticación con Spring Security y JWT

Esta guía explica cómo funciona la autenticación en `parking-service`, qué hace cada pieza y qué falta por implementar.

El esqueleto compila, arranca y ya valida tokens, salvo el emisor. Para completarlo hay que resolver [cuatro `TODO`](#4-qué-falta-por-implementar).

## 1. La idea general

Hay dos flujos distintos:

| | Login | Petición protegida |
| --- | --- | --- |
| **Cuándo ocurre** | Al iniciar sesión y cuando caduca el token | En cada petición a un endpoint protegido |
| **Qué envía el cliente** | Usuario y contraseña | El token |
| **Qué hace el servicio** | Comprueba la contraseña y **genera** un token | **Valida** el token |
| **Quién lo hace** | Nuestro código (`LoginService` y sus adaptadores) | Spring Security, antes de llegar al controlador |
| **Pieza JWT** | `JwtEncoder` | `JwtDecoder` |

Al validar un token no se usan la contraseña ni `LoginService`. El servicio tampoco guarda los tokens ni crea sesiones: la firma permite comprobar que el token lo emitió alguien con la clave y que no se ha modificado.

### Qué contiene un JWT

Un JWT tiene tres partes separadas por puntos: `cabecera.claims.firma`.

- **Cabecera:** indica el algoritmo de firma, en este caso `HS256`.
- **Claims:** son los datos del token.
- **Firma:** se calcula a partir de las otras dos partes y de la clave secreta. Si cambia algo, deja de coincidir.

| Claim | Significado | Valor en este servicio |
| --- | --- | --- |
| `iss` | Quién emitió el token | `parking-service` |
| `sub` | A quién identifica | El nombre de usuario del operador |
| `iat` | Cuándo se emitió | Instante actual en UTC |
| `exp` | Cuándo caduca | `iat` + 30 minutos |

> **Un JWT está firmado, no cifrado.** Cualquiera que lo tenga puede leer sus claims, así que no debe contener contraseñas, matrículas ni otros datos sensibles.

## 2. Flujo de autenticación

### 2.1. Login: generar el token

```mermaid
sequenceDiagram
    actor C as Cliente
    participant W as AuthController
    participant S as LoginService
    participant V as SpringCredentialsVerifier
    participant M as AuthenticationManager
    participant T as JwtTokenIssuer
    participant E as JwtEncoder

    C->>W: POST /auth/login (usuario y contraseña)
    W->>S: login(LoginCommand)
    S->>V: verify(usuario, contraseña)
    V->>M: authenticate(...)
    Note over M: Busca el usuario y compara<br/>la contraseña con el hash BCrypt
    alt Credenciales correctas
        M-->>V: Authentication
        V-->>S: AuthenticatedOperator
        S->>T: issue(operador)
        T->>E: encode(cabecera y claims)
        E-->>T: JWT firmado
        T-->>S: AccessToken
        S-->>W: AccessToken
        W-->>C: 200 y el token
    else Credenciales incorrectas
        M-->>V: BadCredentialsException
        V-->>S: null
        S-->>W: InvalidCredentialsException
        Note over W: AuthExceptionHandler<br/>la traduce a 401
        W-->>C: 401
    end
```

`LoginService` solo conoce las interfaces `CredentialsVerifier` y `TokenIssuer`. El diagrama muestra las clases que las implementan.

### 2.2. Petición protegida: validar el token

```mermaid
sequenceDiagram
    actor C as Cliente
    participant F as BearerTokenAuthenticationFilter
    participant D as JwtDecoder
    participant A as Reglas de acceso
    participant W as Controlador

    C->>F: GET /auth/me (Authorization: Bearer token)
    alt No hay token
        F->>A: Petición sin autenticar
        A-->>C: 401
    else Hay token
        F->>D: decode(token)
        Note over D: Comprueba firma, fechas<br/>y emisor (TODO 4)
        alt Token no válido
            D-->>F: JwtException
            F-->>C: 401
        else Token válido
            D-->>F: Jwt
            Note over F: Guarda la autenticación<br/>en el SecurityContext
            F->>A: Petición autenticada
            A->>W: Acceso permitido
            W-->>C: 200
        end
    end
```

Es una versión simplificada: entre el filtro y `JwtDecoder` intervienen otras clases internas de Spring.

**No hay que escribir un `JwtAuthenticationFilter`.** `BearerTokenAuthenticationFilter` ya lee la cabecera, valida el token y rellena el `SecurityContext`. Se activa con esta línea de `SecurityConfig`:

```kotlin
oauth2ResourceServer { jwt { } }
```

Aunque su nombre incluya OAuth2, no hace falta un servidor externo. Aquí solo usamos la parte de Spring que valida tokens Bearer.

Los controladores pueden recibir un parámetro `Authentication`. Su propiedad `name` contiene el `sub` del token; `AuthController.me` es un ejemplo.

## 3. Piezas necesarias

```mermaid
flowchart TB
    subgraph infrastructure
        AC[AuthController]
        SV[SpringCredentialsVerifier]
        JI[JwtTokenIssuer]
        SC[SecurityConfig]
        JC[JwtConfig]
    end
    subgraph application
        UC([LoginUseCase])
        LS[LoginService]
        CV([CredentialsVerifier])
        TI([TokenIssuer])
    end
    AC -->|usa| UC
    LS -.->|implementa| UC
    LS -->|usa| CV
    LS -->|usa| TI
    SV -.->|implementa| CV
    JI -.->|implementa| TI
    SC -->|AuthenticationManager| SV
    JC -->|JwtEncoder| JI
```

Los nodos redondeados son puertos. Las flechas que salen de `SecurityConfig` y `JwtConfig` indican qué bean aporta cada una.

### `application`: sin Spring

| Pieza | Responsabilidad | Estado |
| --- | --- | --- |
| `LoginUseCase` y `LoginCommand` | Puerto de entrada y sus datos | Hecho |
| `CredentialsVerifier` | Puerto de salida para comprobar credenciales | Hecho |
| `TokenIssuer` | Puerto de salida para emitir tokens | Hecho |
| `AuthenticatedOperator` y `AccessToken` | Datos que intercambian los puertos | Hecho |
| `InvalidCredentialsException` | Error funcional, sin código HTTP | Hecho |
| `LoginService` | Coordina el login | **TODO 1** |

### `infrastructure`: Spring, HTTP y JWT

| Pieza | Responsabilidad | Estado |
| --- | --- | --- |
| `SecurityConfig` | Define las rutas públicas y protegidas, el operador, BCrypt y `AuthenticationManager` | Hecho |
| `SecurityProperties` | Lee la configuración y la comprueba al arrancar | Hecho |
| `SpringCredentialsVerifier` | Implementa `CredentialsVerifier` | **TODO 2** |
| `JwtTokenIssuer` | Implementa `TokenIssuer` | **TODO 3** |
| `JwtConfig` | Crea la clave, `JwtEncoder` y `JwtDecoder` | Funciona; falta validar el emisor (**TODO 4**) |
| `AuthController` | Expone `/auth/login` y `/auth/me` | Hecho |
| `AuthExceptionHandler` | Traduce `InvalidCredentialsException` a 401 | Hecho |

### `bootstrap`: composición

| Pieza | Responsabilidad | Estado |
| --- | --- | --- |
| `AuthConfiguration` | Crea el bean de `LoginService` y el reloj UTC | Hecho |
| `application.yaml` | Define la configuración y lee los secretos del entorno | Hecho |

`domain` no cambia: iniciar sesión no es una regla de negocio de los aparcamientos. Tampoco las plazas y las estancias deben saber que existe un JWT.

### Dependencias

- **`infrastructure`:** `spring-boot-starter-security-oauth2-resource-server`. Incluye Spring Security y lo necesario para firmar y validar JWT, así que no hace falta añadir `jjwt`.
- **`bootstrap`, solo para tests:** `spring-boot-starter-security-oauth2-resource-server-test`. Aplica los filtros de seguridad en MockMvc.

Muchos tutoriales usan `spring-boot-starter-oauth2-resource-server`, que es el nombre anterior a Spring Boot 4.

## 4. Qué falta por implementar

Cada `TODO` explica los pasos en el propio código. Recomendamos seguir este orden. En cada paso, quita el `@Disabled` de los tests indicados y comprueba que pasan.

| Paso | Dónde | Qué hay que hacer | Test que debe pasar |
| --- | --- | --- | --- |
| **TODO 1** | `LoginService` | Coordinar los dos puertos | `LoginServiceTest` (2 tests) |
| **TODO 2** | `SpringCredentialsVerifier` | Comprobar las credenciales | `contraseña incorrecta y usuario inexistente dan la misma respuesta` |
| **TODO 3** | `JwtTokenIssuer` | Generar y firmar el JWT | `el token obtenido en el login da acceso a un endpoint protegido` |
| **TODO 4** | `JwtConfig` | Validar el emisor sin dejar de validar las fechas | `se rechaza un token con otro emisor` |

Salvo `LoginServiceTest`, los tests están en `AuthenticationFlowTests`. En `LoginServiceTest`, el `@Disabled` está sobre la clase.

Para ejecutar todos los tests:

```bash
./gradlew test          # Linux o macOS
.\gradlew.bat test      # Windows
```

Está terminado cuando pasan los 13 tests sin ningún `@Disabled` y funciona la [prueba manual](#52-probar-el-flujo).

## 5. Ejecutar y probar

### 5.1. Configurar los secretos

| Variable | Contenido | Obligatoria |
| --- | --- | --- |
| `JWT_SECRET` | Clave aleatoria de al menos 32 bytes, en Base64 | Sí |
| `OPERATOR_PASSWORD_HASH` | Hash BCrypt de la contraseña, no la contraseña | Sí |
| `OPERATOR_USERNAME` | Usuario; por defecto, `operador` | No |

**No subas estos valores al repositorio.** Si `JWT_SECRET` se filtra, cualquiera puede crear tokens válidos. Los valores de `bootstrap/src/test/resources/config/` son solo para tests.

1. Genera `JWT_SECRET`.

   En Linux o macOS:

   ```bash
   openssl rand -base64 32
   ```

   En PowerShell:

   ```powershell
   $bytes = New-Object byte[] 32
   [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   ```

2. Genera el hash de la contraseña con Docker. Cambia `mi-clave` por la tuya:

   ```bash
   docker run --rm httpd:2.4-alpine htpasswd -nbBC 10 operador mi-clave
   ```

   El resultado tiene la forma `operador:$2y$10$...`. Copia solo lo que va **después de los dos puntos**.

3. Define las variables y arranca el servicio. Usa **comillas simples**: con comillas dobles, la terminal interpretaría los `$` y estropearía el hash.

   En Linux o macOS:

   ```bash
   export JWT_SECRET='...'
   export OPERATOR_PASSWORD_HASH='$2y$10$...'
   ./gradlew :bootstrap:bootRun
   ```

   En PowerShell:

   ```powershell
   $env:JWT_SECRET = '...'
   $env:OPERATOR_PASSWORD_HASH = '$2y$10$...'
   .\gradlew.bat :bootstrap:bootRun
   ```

   En IntelliJ, añádelas en *Run > Edit Configurations > Environment variables*, sin comillas. No guardes esa configuración en el repositorio.

### 5.2. Probar el flujo

Estos comandos son para Linux, macOS o Git Bash. También puedes hacer las mismas peticiones con Postman o el cliente HTTP de IntelliJ. El login responde 500 hasta que se completan los `TODO` 1, 2 y 3.

```bash
# 1. Sin token: 401
curl -i http://localhost:8080/auth/me

# 2. Login: 200 y un token
curl -i -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"operador","password":"mi-clave"}'

# 3. Con el accessToken del paso anterior: 200
curl -i http://localhost:8080/auth/me -H 'Authorization: Bearer PEGA_AQUI_EL_TOKEN'
```

Respuesta del login:

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "expiresAt": "2026-11-30T16:43:33.421475590Z",
  "tokenType": "Bearer"
}
```

### 5.3. Respuestas esperadas

| Situación | Código | Quién responde |
| --- | --- | --- |
| Login correcto | 200 | `AuthController` |
| Falta el usuario o la contraseña en el JSON | 400 | Spring MVC |
| Usuario o contraseña incorrectos | 401, con el mismo mensaje en ambos casos | `AuthExceptionHandler` |
| Falta el token en una ruta protegida | 401 | Filtros de seguridad |
| Token manipulado, caducado o, tras el TODO 4, de otro emisor | 401 | Filtros de seguridad |
| Ruta inexistente sin token | 401 | Filtros de seguridad |
| Ruta inexistente con un token válido | 404 | Spring MVC |

Un **401** significa que el servicio no ha podido autenticar al cliente. Un **403** significa que sabe quién es, pero no tiene permiso. De momento solo hay un perfil, así que ninguna regla de acceso distingue permisos.

## 6. Problemas frecuentes

| Síntoma | Causa probable |
| --- | --- |
| El servicio no arranca y menciona `JWT_SECRET` u `OPERATOR_PASSWORD_HASH` | La variable falta o no es válida. Si usas IntelliJ, comprueba que esté en su configuración de ejecución. |
| El login siempre devuelve 401 | El hash no corresponde a la contraseña. También ocurre si se envía una cabecera `Authorization` con un token no válido: **Spring lo valida incluso en rutas públicas**. Quítala, sobre todo si Postman la añade automáticamente. |
| El login devuelve 500 | Busca la excepción en los logs. Si es `NotImplementedError`, queda un `TODO` por completar. |
| Aparece `Failed to select a JWK signing key` al generar el token | Falta indicar `HS256` en `JwsHeader`. Sin cabecera, el encoder usa `RS256`, que necesita otro tipo de clave. |
| Un token recién caducado sigue funcionando | Spring admite 60 segundos de desfase entre relojes. |
| Todos los tokens dejan de funcionar al reiniciar | `JWT_SECRET` ha cambiado. Para conservarlos, hay que mantener la misma clave. |
| Un endpoint nuevo devuelve 401 | Es lo esperado: todas las rutas están protegidas salvo las que se abren en `SecurityConfig`. Envía un token; no añadas `permitAll` solo para que funcione. |

Al buscar ayuda, descarta los ejemplos con `WebSecurityConfigurerAdapter`, `antMatchers` o `authorizeRequests`. Son de versiones antiguas de Spring Security.

## 7. Decisiones y límites

| Decisión | Motivo | Cuándo revisarla |
| --- | --- | --- |
| Un solo operador, definido por configuración | Los casos de uso excluyen la gestión de usuarios y plantean un único perfil | Si se necesitan varios usuarios: cambiar el bean `UserDetailsService` por uno que lea de la base de datos |
| Sin roles | Con un único perfil, basta con exigir autenticación | Si hay varios perfiles: añadir un claim de roles, convertirlo en permisos con `JwtAuthenticationConverter` y usarlos en las reglas de acceso |
| Firma `HS256`, con una clave compartida | Es la opción más sencilla si el mismo servicio genera y valida los tokens | Si el segundo microservicio valida estos tokens: usar `RS256`. Con `HS256` necesitaría la clave secreta y también podría **generar** tokens. Con `RS256` le basta la clave pública. También habría que valorar el claim `aud` para indicar a qué servicio va dirigido cada token |
| Tokens de 30 minutos, sin renovación ni revocación | Mantiene el servicio sin estado y limita el tiempo de uso de un token robado | Si se necesita cerrar sesión desde el servidor o mantener sesiones largas |
| CSRF desactivado | El navegador no envía el token automáticamente, porque va en `Authorization` | Si el token se guarda en una cookie: hay que activar la protección CSRF |

Antes de usar el servicio fuera de una demo controlada, hacen falta como mínimo **HTTPS** y un **límite de intentos de login**. Sin HTTPS, se podrían interceptar la contraseña y el token. El esqueleto no incluye ninguna de las dos cosas.

## 8. Referencias

- [Spring Security: validación de JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html)
- [Spring Security: usuario y contraseña](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/index.html)
- [Spring Security: configuración con Kotlin](https://docs.spring.io/spring-security/reference/servlet/configuration/kotlin.html)
- [RFC 7519: JSON Web Token](https://www.rfc-editor.org/rfc/rfc7519)
