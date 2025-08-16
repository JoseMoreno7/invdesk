package service;

import db.Db;

import java.math.BigDecimal;
import java.sql.*;
import java.util.List;

public class CanjeService {

    public enum Tipo { SALIDA, ENTRADA }

    public static class Det {
        public int idArticulo;
        public Integer idLote;     // puede ser null
        public BigDecimal cantidad;
        public Det(int idArticulo, Integer idLote, BigDecimal cantidad) {
            this.idArticulo = idArticulo;
            this.idLote = idLote;
            this.cantidad = cantidad;
        }
    }

    /**
     * Registra un canje:
     *  - SALIDA: ↓ stock y kardex CANJE_OUT
     *  - ENTRADA: ↑ stock y kardex CANJE_IN
     * Guarda cabecera en dbo.canje (con proveedor_destino si aplica) y detalles en dbo.canje_det.
     * @return id_canje generado
     */
    public int registrarCanje(Tipo tipo, int idAlmacen, Integer idProveedorDestino,
                              String docSerie, String docNumero, List<Det> detalles) {

        String insCab = "INSERT INTO dbo.canje(id_almacen, proveedor_destino) VALUES(?, ?)";
        String insDet = "INSERT INTO dbo.canje_det(id_canje, id_articulo, id_lote, cantidad) VALUES(?,?,?,?)";

        String upsertStock = "{CALL dbo.sp_stock_upsert(?, ?, ?, ?)}";

        String kxOut = """
            INSERT INTO dbo.kardex(fecha, id_articulo, id_lote, id_almacen, tipo_mov, doc_modulo,
                                   doc_serie, doc_numero, referencia, cantidad_in, cantidad_out, costo_unit)
            VALUES (SYSUTCDATETIME(), ?, ?, ?, 'CANJE_OUT', 'CANJE', ?, ?, ?, 0, ?, 0)
            """;

        String kxIn = """
            INSERT INTO dbo.kardex(fecha, id_articulo, id_lote, id_almacen, tipo_mov, doc_modulo,
                                   doc_serie, doc_numero, referencia, cantidad_in, cantidad_out, costo_unit)
            VALUES (SYSUTCDATETIME(), ?, ?, ?, 'CANJE_IN', 'CANJE', ?, ?, ?, ?, 0, 0)
            """;

        try (Connection cn = Db.getConnection()) {
            cn.setAutoCommit(false);
            int idCanje;

            // Cabecera
            try (PreparedStatement ps = cn.prepareStatement(insCab, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idAlmacen);
                if (idProveedorDestino == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, idProveedorDestino);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("No se obtuvo id_canje.");
                    idCanje = rs.getInt(1);
                }
            }

            try (PreparedStatement psDet = cn.prepareStatement(insDet);
                 CallableStatement csStock = cn.prepareCall(upsertStock);
                 PreparedStatement psKxOut = cn.prepareStatement(kxOut);
                 PreparedStatement psKxIn  = cn.prepareStatement(kxIn)) {

                for (Det d : detalles) {
                    // detalle
                    psDet.setInt(1, idCanje);
                    psDet.setInt(2, d.idArticulo);
                    if (d.idLote == null) psDet.setNull(3, Types.INTEGER); else psDet.setInt(3, d.idLote);
                    psDet.setBigDecimal(4, d.cantidad);
                    psDet.executeUpdate();

                    if (tipo == Tipo.SALIDA) {
                        // ↓ stock
                        csStock.setInt(1, d.idArticulo);
                        csStock.setInt(2, idAlmacen);
                        if (d.idLote == null) csStock.setNull(3, Types.INTEGER); else csStock.setInt(3, d.idLote);
                        csStock.setBigDecimal(4, d.cantidad.negate());
                        csStock.execute();

                        // kardex OUT
                        psKxOut.setInt(1, d.idArticulo);
                        if (d.idLote == null) psKxOut.setNull(2, Types.INTEGER); else psKxOut.setInt(2, d.idLote);
                        psKxOut.setInt(3, idAlmacen);
                        psKxOut.setString(4, docSerie);
                        psKxOut.setString(5, docNumero);
                        psKxOut.setString(6, "CANJE " + idCanje);
                        psKxOut.setBigDecimal(7, d.cantidad);
                        psKxOut.executeUpdate();
                    } else {
                        // ↑ stock
                        csStock.setInt(1, d.idArticulo);
                        csStock.setInt(2, idAlmacen);
                        if (d.idLote == null) csStock.setNull(3, Types.INTEGER); else csStock.setInt(3, d.idLote);
                        csStock.setBigDecimal(4, d.cantidad);
                        csStock.execute();

                        // kardex IN
                        psKxIn.setInt(1, d.idArticulo);
                        if (d.idLote == null) psKxIn.setNull(2, Types.INTEGER); else psKxIn.setInt(2, d.idLote);
                        psKxIn.setInt(3, idAlmacen);
                        psKxIn.setString(4, docSerie);
                        psKxIn.setString(5, docNumero);
                        psKxIn.setString(6, "CANJE " + idCanje);
                        psKxIn.setBigDecimal(7, d.cantidad);
                        psKxIn.executeUpdate();
                    }
                }
            }

            cn.commit();
            return idCanje;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error registrando canje", e);
        }
    }
}
