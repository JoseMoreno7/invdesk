package service;

import db.Db;

import java.math.BigDecimal;
import java.sql.*;
import java.util.List;

public class VentaService {

    public static class Det {
        public int idArticulo;
        public Integer idLote;      // puede ser null
        public BigDecimal cantidad;
        public BigDecimal precioUnit;
        public Det(int idArticulo, Integer idLote, BigDecimal cantidad, BigDecimal precioUnit) {
            this.idArticulo = idArticulo;
            this.idLote = idLote;
            this.cantidad = cantidad;
            this.precioUnit = precioUnit;
        }
    }

    /** Inserta venta/detalle, descuenta stock con sp_stock_upsert (-cantidad) y registra kardex VENTA. */
    public int registrarVenta(int idCliente, int idAlmacen, String docSerie, String docNumero, List<Det> detalles) {
        String insCab = "INSERT INTO dbo.venta(id_cliente, id_almacen, doc_serie, doc_numero) VALUES(?,?,?,?)";
        String insDet = "INSERT INTO dbo.venta_det(id_venta, id_articulo, id_lote, cantidad, precio_unit) VALUES(?,?,?,?,?)";
        String upsertStock = "{CALL dbo.sp_stock_upsert(?, ?, ?, ?)}";
        String insKardex = """
            INSERT INTO dbo.kardex(fecha, id_articulo, id_lote, id_almacen, tipo_mov, doc_modulo,
                                   doc_serie, doc_numero, referencia, cantidad_in, cantidad_out, costo_unit)
            VALUES (SYSUTCDATETIME(), ?, ?, ?, 'VENTA', 'VENTA', ?, ?, ?, 0, ?, ?)
            """;
        String updTotal = "UPDATE dbo.venta SET total=? WHERE id_venta=?";

        try (Connection cn = Db.getConnection()) {
            cn.setAutoCommit(false);
            int idVenta;

            // Cabecera
            try (PreparedStatement ps = cn.prepareStatement(insCab, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idCliente);
                ps.setInt(2, idAlmacen);
                ps.setString(3, docSerie);
                ps.setString(4, docNumero);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("No se obtuvo id_venta.");
                    idVenta = rs.getInt(1);
                }
            }

            BigDecimal total = BigDecimal.ZERO;

            try (PreparedStatement psDet = cn.prepareStatement(insDet);
                 CallableStatement csStock = cn.prepareCall(upsertStock);
                 PreparedStatement psKx = cn.prepareStatement(insKardex)) {

                for (Det d : detalles) {
                    // detalle
                    psDet.setInt(1, idVenta);
                    psDet.setInt(2, d.idArticulo);
                    if (d.idLote == null) psDet.setNull(3, Types.INTEGER); else psDet.setInt(3, d.idLote);
                    psDet.setBigDecimal(4, d.cantidad);
                    psDet.setBigDecimal(5, d.precioUnit);
                    psDet.executeUpdate();

                    // stock - (salida)
                    csStock.setInt(1, d.idArticulo);
                    csStock.setInt(2, idAlmacen);
                    if (d.idLote == null) csStock.setNull(3, Types.INTEGER); else csStock.setInt(3, d.idLote);
                    csStock.setBigDecimal(4, d.cantidad.negate()); // -sale
                    csStock.execute();

                    // kardex VENTA (salida)
                    psKx.setInt(1, d.idArticulo);
                    if (d.idLote == null) psKx.setNull(2, Types.INTEGER); else psKx.setInt(2, d.idLote);
                    psKx.setInt(3, idAlmacen);
                    psKx.setString(4, docSerie);
                    psKx.setString(5, docNumero);
                    psKx.setString(6, "VENTA " + idVenta);
                    psKx.setBigDecimal(7, d.cantidad);      // out
                    psKx.setBigDecimal(8, d.precioUnit);    // guardamos precio en costo_unit
                    psKx.executeUpdate();

                    total = total.add(d.cantidad.multiply(d.precioUnit));
                }
            }

            // total
            try (PreparedStatement ps = cn.prepareStatement(updTotal)) {
                ps.setBigDecimal(1, total);
                ps.setInt(2, idVenta);
                ps.executeUpdate();
            }

            cn.commit();
            return idVenta;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error registrando venta", e);
        }
    }
}
