package com.arqpruebas.transaccion;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Transacción registrada en la base de datos. La tabla se llama "transacciones" porque
 * TRANSACTION es palabra reservada en varios motores SQL.
 */
@Entity(name = "Transaccion")
@Table(name = "transacciones")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "descripcion", nullable = false, length = 120)
    private String descripcion;

    @Column(name = "monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    protected Transaction() {
        // Requerido por JPA
    }

    public Transaction(String descripcion, BigDecimal monto, LocalDateTime fechaCreacion) {
        this.descripcion = descripcion;
        this.monto = monto;
        this.fechaCreacion = fechaCreacion;
    }

    public Long getId() {
        return id;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    @Override
    public String toString() {
        return "Transaction[" + descripcion + ", " + monto + ", " + fechaCreacion + "]";
    }
}
