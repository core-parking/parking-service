package es.parkingmanager.parking.application.auth

/**
 * Error funcional, sin códigos HTTP: el adaptador web lo traduce a 401.
 * No distingue entre usuario inexistente y contraseña incorrecta para no revelar qué usuarios existen.
 */
class InvalidCredentialsException : RuntimeException("Credenciales no válidas")
