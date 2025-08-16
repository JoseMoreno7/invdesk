package service;

import db.Db;

import java.math.BigDecimal;
import java.sql.*;
import java.util.List;

public class AjusteFisicoService {

    public static class Det {
        public int idArticulo;
        public Integer idLote;           // puede ser null
        public BigDecimal cantidadDiff;  // +ingresa / -sale
        public Det(int idArticulo, Integer idLote, BigDecimal cantidadDiff) {
            this.idArticulo = idArticulo;
            this.idLote = idLote;
            this.cantidadDiff = cantidadDiff;
        }
    }

    /**
     * Crea ajuste (cab+det), aplica stock con sp_stock_upsert (+/-) y escribe kardex IN/OUT.
     * Devuelve id_ajuste generado.
     */
    public int registrarAjuste(int idAlmacen, String motivo, String docSerie, String docNumero, List<Det> detalles) {
        String insCab = "INSERT INTO dbo.ajuste_fisico(id_almacen, motivo) VALUES(?,?)";
        String insDet = "INSERT INTO dbo.ajuste_fisico_det(id_ajuste, id_articulo, id_lote, cantidad_diff) VALUES(?,?,?,?)";
        String upsertStock = "{CALL dbo.sp_stock_upsert(?, ?, ?, ?)}";

        String kxIn = """
            INSERT INTO dbo.kardex(fecha, id_articulo, id_lote, id_almacen, tipo_mov, doc_modulo,
                                   doc_serie, doc_numero, referencia, cantidad_in, cantidad_out, costo_unit)
            VALUES (SYSUTCDATETIME(), ?, ?, ?, 'AJUSTE_IN', 'AJUSTE', ?, ?, ?, ?, 0, 0)
            """;
        String kxOut = """
            INSERT INTO dbo.kardex(fecha, id_articulo, id_lote, id_almacen, tipo_mov, doc_modulo,
                                   doc_serie, doc_numero, referencia, cantidad_in, cantidad_out, costo_unit)
            VALUES (SYSUTCDATETIME(), ?, ?, ?, 'AJUSTE_OUT', 'AJUSTE', ?, ?, ?, 0, ?, 0)
            """;

        try (Connection cn = Db.getConnection()) {
            cn.setAutoCommit(false);
            int idAjuste;

            // Cabecera
            try (PreparedStatement ps = cn.prepareStatement(insCab, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idAlmacen);
                ps.setString(2, motivo);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("No se obtuvo id_ajuste.");
                    idAjuste = rs.getInt(1);
                }
            }

            try (PreparedStatement psDet = cn.prepareStatement(insDet);
                 CallableStatement csStock = cn.prepareCall(upsertStock);
                 PreparedStatement psKxIn  = cn.prepareStatement(kxIn);
                 PreparedStatement psKxOut = cn.prepareStatement(kxOut)) {

                for (Det d : detalles) {
                    // Detalle
                    psDet.setInt(1, idAjuste);
                    psDet.setInt(2, d.idArticulo);
                    if (d.idLote == null) psDet.setNull(3, Types.INTEGER); else psDet.setInt(3, d.idLote);
                    psDet.setBigDecimal(4, d.cantidadDiff);
                    psDet.executeUpdate();

                    // Stock (+/-)
                    csStock.setInt(1, d.idArticulo);
                    csStock.setInt(2, idAlmacen);
                    if (d.idLote == null) csStock.setNull(3, Types.INTEGER); else csStock.setInt(3, d.idLote);
                    csStock.setBigDecimal(4, d.cantidadDiff);
                    csStock.execute();

                    // Kardex
                    if (d.cantidadDiff.signum() >= 0) {
                        psKxIn.setInt(1, d.idArticulo);
                        if (d.idLote == null) psKxIn.setNull(2, Types.INTEGER); else psKxIn.setInt(2, d.idLote);
                        psKxIn.setInt(3, idAlmacen);
                        psKxIn.setString(4, docSerie);
                        psKxIn.setString(5, docNumero);
                        psKxIn.setString(6, "AJUSTE " + idAjuste);
                        psKxIn.setBigDecimal(7, d.cantidadDiff.abs());
                        psKxIn.executeUpdate();
                    } else {
                        psKxOut.setInt(1, d.idArticulo);
                        if (d.idLote == null) psKxOut.setNull(2, Types.INTEGER); else psKxOut.setInt(2, d.idLote);
                        psKxOut.setInt(3, idAlmacen);
                        psKxOut.setString(4, docSerie);
                        psKxOut.setString(5, docNumero);
                        psKxOut.setString(6, "AJUSTE " + idAjuste);
                        psKxOut.setBigDecimal(7, d.cantidadDiff.abs());
                        psKxOut.executeUpdate();
                    }
                }
            }

            cn.commit();
            return idAjuste;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error registrando ajuste físico", e);
        }
    }
}
