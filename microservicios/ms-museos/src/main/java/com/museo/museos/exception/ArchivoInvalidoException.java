package com.museo.museos.exception;

/** Se transforma en HTTP 400: archivo vacío o de un tipo no permitido. */
public class ArchivoInvalidoException extends RuntimeException {
    public ArchivoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
