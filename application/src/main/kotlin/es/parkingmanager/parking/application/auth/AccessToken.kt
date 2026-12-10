package es.parkingmanager.parking.application.auth

import java.time.Instant

// No es `data class` a propósito: su toString() escribiría el token en los logs.
class AccessToken(val value: String, val expiresAt: Instant)
