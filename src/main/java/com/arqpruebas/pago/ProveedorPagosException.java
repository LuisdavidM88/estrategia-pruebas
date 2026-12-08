package com.arqpruebas.pago;

/** El proveedor respondió con un estado no previsto en el contrato (por ejemplo, 503). */
public class ProveedorPagosException extends RuntimeException {

    private final int estadoHttp;

    public ProveedorPagosException(int estadoHttp) {
        super("Respuesta inesperada del proveedor de pagos: HTTP " + estadoHttp);
        this.estadoHttp = estadoHttp;
    }

    public int getEstadoHttp() {
        return estadoHttp;
    }
}
