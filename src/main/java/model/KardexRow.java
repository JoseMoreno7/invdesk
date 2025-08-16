package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class KardexRow {
    public final LocalDateTime fecha;
    public final String almacen;
    public final String codigo;
    public final String descripcion;
    public final String nroLote;     // puede ser null
    public final String tipoMov;     // COMPRA, VENTA, etc.
    public final String docModulo;   // COMPRA, VENTA, TRANSF, AJUSTE, ...
    public final String docSerie;    // puede ser null
    public final String docNumero;   // puede ser null
    public final BigDecimal inQty;
    public final BigDecimal outQty;
    public final BigDecimal costoUnit;

    public KardexRow(LocalDateTime fecha, String almacen, String codigo, String descripcion,
                     String nroLote, String tipoMov, String docModulo, String docSerie,
                     String docNumero, BigDecimal inQty, BigDecimal outQty, BigDecimal costoUnit) {
        this.fecha = fecha;
        this.almacen = almacen;
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.nroLote = nroLote;
        this.tipoMov = tipoMov;
        this.docModulo = docModulo;
        this.docSerie = docSerie;
        this.docNumero = docNumero;
        this.inQty = inQty;
        this.outQty = outQty;
        this.costoUnit = costoUnit;
    }
}
