package es.parkingmanager.parking.application.auth.port.output

import es.parkingmanager.parking.application.auth.AccessToken
import es.parkingmanager.parking.application.auth.AuthenticatedOperator

/** Puerto de salida: emite un token. Que sea un JWT es un detalle del adaptador. */
interface TokenIssuer {

    fun issue(operator: AuthenticatedOperator): AccessToken
}
