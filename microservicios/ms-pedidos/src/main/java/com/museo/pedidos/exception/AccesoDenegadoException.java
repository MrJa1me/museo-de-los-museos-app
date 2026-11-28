package com.museo.pedidos.exception;

/** Se transforma en HTTP 403: la acción es sobre un recurso de otro usuario. */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
