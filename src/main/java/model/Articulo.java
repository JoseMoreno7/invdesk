package model;

import java.math.BigDecimal;

public class Articulo {
    private final int id;
    private final String codigo;
    private final String descripcion;
    private final BigDecimal costoStd;

    public Articulo(int id, String codigo, String descripcion, BigDecimal costoStd) {
        this.id = id; this.codigo = codigo; this.descripcion = descripcion; this.costoStd = costoStd;
    }
    public int getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getDescripcion() { return descripcion; }
    public BigDecimal getCostoStd() { return costoStd; }

    @Override public String toString() { return codigo + " - " + descripcion; }
}
