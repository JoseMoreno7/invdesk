package service;

import db.Db;

import java.sql.*;
import java.math.BigDecimal;
import java.util.List;

public class CompraService {

    public static class Det {
        public int idArticulo;
        public Integer idLote;     // puede ser null
        public BigDecimal cantidad;
        public BigDecimal costoUnit;
        public Det(int idArticulo, Integer idLote, BigDecimal cantidad, BigDecimal costoUnit) {
            this.idArticulo = idArticulo;
            this.idLote = idLote;
            this.cantidad = cantidad;
            this.costoUnit = costoUnit;
        }
    }

    /** Inserta cabecera/detalle, actualiza stock con sp_stock_upsert y registra kardex. */
    public int registrarCompra(int idProveedor, int idAlmacen, String docSerie, String docNumero, List<Det> detalles) {
        String insCab = "INSERT INTO dbo.compra(id_proveedor, id_almacen, doc_serie, doc_numero) VALUES(?,?,?,?)";
        String insDet = "INSERT INTO dbo.compra_det(id_compra, id_articulo, id_lote, cantidad, costo_unit) VALUES(?,?,?,?,?)";
        String upsertStock = "{CALL dbo.sp_stock_upsert(?, ?, ?, ?)}";
        String insKardex = """
            INSERT INTO dbo.kardex(fecha, id_articulo, id_lote, id_almacen, tipo_mov, doc_modulo,
                                   doc_serie, doc_numero, referencia, cantidad_in, cantidad_out, costo_unit)
            VALUES (SYSUTCDATETIME(), ?, ?, ?, 'COMPRA', 'COMPRA', ?, ?, ?, ?, 0, ?)
            """;
        String updTotal = "UPDATE dbo.compra SET total=? WHERE id_compra=?";

        try (Connection cn = Db.getConnection()) {
            cn.setAutoCommit(false);
            int idCompra;

            // cabecera
            try (PreparedStatement ps = cn.prepareStatement(insCab, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idProveedor);
                ps.setInt(2, idAlmacen);
                ps.setString(3, docSerie);
                ps.setString(4, docNumero);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("No se obtuvo id_compra.");
                    idCompra = rs.getInt(1);
                }
            }

            BigDecimal total = BigDecimal.ZERO;

            // detalles
            try (PreparedStatement psDet = cn.prepareStatement(insDet);
                 CallableStatement csStock = cn.prepareCall(upsertStock);
                 PreparedStatement psKx = cn.prepareStatement(insKardex)) {

                for (Det d : detalles) {
                    // detalle
                    psDet.setInt(1, idCompra);
                    psDet.setInt(2, d.idArticulo);
                    if (d.idLote == null) psDet.setNull(3, Types.INTEGER); else psDet.setInt(3, d.idLote);
                    psDet.setBigDecimal(4, d.cantidad);
                    psDet.setBigDecimal(5, d.costoUnit);
                    psDet.executeUpdate();

                    // stock +
                    csStock.setInt(1, d.idArticulo);
                    csStock.setInt(2, idAlmacen);
                    if (d.idLote == null) csStock.setNull(3, Types.INTEGER); else csStock.setInt(3, d.idLote);
                    csStock.setBigDecimal(4, d.cantidad); // +ingresa
                    csStock.execute();

                    // kardex COMPRA (entrada)
                    psKx.setInt(1, d.idArticulo);
                    if (d.idLote == null) psKx.setNull(2, Types.INTEGER); else psKx.setInt(2, d.idLote);
                    psKx.setInt(3, idAlmacen);
                    psKx.setString(4, docSerie);
                    psKx.setString(5, docNumero);
                    psKx.setString(6, "COMPRA " + idCompra);
                    psKx.setBigDecimal(7, d.cantidad);
                    psKx.setBigDecimal(8, d.costoUnit);
                    psKx.executeUpdate();

                    total = total.add(d.cantidad.multiply(d.costoUnit));
                }
            }

            // total
            try (PreparedStatement ps = cn.prepareStatement(updTotal)) {
                ps.setBigDecimal(1, total);
                ps.setInt(2, idCompra);
                ps.executeUpdate();
            }

            cn.commit();
            return idCompra;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error registrando compra", e);
        }
    }
}
