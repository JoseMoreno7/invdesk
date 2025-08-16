package model;

import java.math.BigDecimal;

public class StockRow {
    public final int idAlmacen;
    public final String almacen;
    public final int idArticulo;
    public final String codigo;
    public final String descripcion;
    public final Integer idLote;     // puede ser null
    public final String nroLote;     // puede ser null
    public final BigDecimal cantidad;

    public StockRow(int idAlmacen, String almacen, int idArticulo, String codigo, String descripcion,
                    Integer idLote, String nroLote, BigDecimal cantidad) {
        this.idAlmacen = idAlmacen;
        this.almacen = almacen;
        this.idArticulo = idArticulo;
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.idLote = idLote;
        this.nroLote = nroLote;
        this.cantidad = cantidad;
    }
}
