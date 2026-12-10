package es.parkingmanager.parking.application.auth.port.output

import es.parkingmanager.parking.application.auth.AuthenticatedOperator

/** Puerto de salida: comprueba credenciales sin que el núcleo sepa dónde ni cómo se guardan. */
interface CredentialsVerifier {

    /** Devuelve el operador si las credenciales son correctas, o `null` en cualquier otro caso. */
    fun verify(username: String, password: String): AuthenticatedOperator?
}
