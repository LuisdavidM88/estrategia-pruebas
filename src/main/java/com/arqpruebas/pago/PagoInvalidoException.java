package com.arqpruebas.pago;

/** El proveedor no pudo procesar la solicitud por datos inválidos (HTTP 422). */
public class PagoInvalidoException extends RuntimeException {

    private final String codigo;

    public PagoInvalidoException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
