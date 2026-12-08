package com.arqpruebas.comision;

import java.util.List;

/**
 * Fuente de los tramos de comisión vigentes. En producción podría leerlos de una base de datos
 * o de un servicio de configuración; en las pruebas unitarias se reemplaza con un mock de Mockito.
 */
public interface TramoRepository {

    /** Devuelve los tramos ordenados de menor a mayor límite; el último no tiene tope. */
    List<TramoComision> tramosVigentes();
}
