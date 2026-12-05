package com.museo.usuarios.exception;

/** Se transforma en HTTP 401: correo, contraseña o rol incorrectos, o token inválido. */
public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
