package com.arqpruebas.transaccion;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio de transacciones con dos formas de consultar por rango de fechas.
 */
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Rango semiabierto [desde, hasta): incluye el instante inicial y excluye el final.
     * Es la forma recomendada para periodos consecutivos (por ejemplo, un mes completo),
     * porque una transacción en el borde nunca cae en dos periodos a la vez.
     */
    @Query("""
            select t from Transaccion t
            where t.fechaCreacion >= :desde and t.fechaCreacion < :hasta
            order by t.fechaCreacion
            """)
    List<Transaction> buscarEnRango(@Param("desde") LocalDateTime desde,
                                    @Param("hasta") LocalDateTime hasta);

    /**
     * Consulta derivada de Spring Data con BETWEEN: incluye ambos extremos [desde, hasta].
     */
    List<Transaction> findByFechaCreacionBetweenOrderByFechaCreacionAsc(LocalDateTime desde,
                                                                         LocalDateTime hasta);
}
