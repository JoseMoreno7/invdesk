package service;

import db.Db;

import java.math.BigDecimal;
import java.sql.*;
import java.util.List;

public class TransferenciaService {

    public static class Det {
        public int idArticulo;
        public Integer idLote;      // puede ser null
        public BigDecimal cantidad;
        public Det(int idArticulo, Integer idLote, BigDecimal cantidad) {
            this.idArticulo = idArticulo;
            this.idLote = idLote;
            this.cantidad = cantidad;
        }
    }

    /**
     * Crea transferencia (cab+det), descuenta en origen, ingresa en destino y escribe kardex OUT/IN.
     * @return id_transf generado
     */
    public int registrarTransferencia(int idAlmOrigen, int idAlmDestino, String docSerie, String docNumero,
                                      List<Det> detalles) {
        if (idAlmOrigen == idAlmDestino) throw new IllegalArgumentException("El almacén origen y destino no pueden ser iguales.");

        String insCab = "INSERT INTO dbo.transferencia(alm_origen, alm_destino) VALUES(?,?)";
        String insDet = "INSERT INTO dbo.transferencia_det(id_transf, id_articulo, id_lote, cantidad) VALUES(?,?,?,?)";
        String upsertStock = "{CALL dbo.sp_stock_upsert(?, ?, ?, ?)}";

        String kxOut = """
            INSERT INTO dbo.kardex(fecha, id_articulo, id_lote, id_almacen, tipo_mov, doc_modulo,
                                   doc_serie, doc_numero, referencia, cantidad_in, cantidad_out, costo_unit)
            VALUES (SYSUTCDATETIME(), ?, ?, ?, 'TRANSF_OUT', 'TRANSF', ?, ?, ?, 0, ?, 0)
            """;
        String kxIn = """
            INSERT INTO dbo.kardex(fecha, id_articulo, id_lote, id_almacen, tipo_mov, doc_modulo,
                                   doc_serie, doc_numero, referencia, cantidad_in, cantidad_out, costo_unit)
            VALUES (SYSUTCDATETIME(), ?, ?, ?, 'TRANSF_IN', 'TRANSF', ?, ?, ?, ?, 0, 0)
            """;

        try (Connection cn = Db.getConnection()) {
            cn.setAutoCommit(false);
            int idTransf;

            // Cabecera
            try (PreparedStatement ps = cn.prepareStatement(insCab, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idAlmOrigen);
                ps.setInt(2, idAlmDestino);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("No se obtuvo id_transf.");
                    idTransf = rs.getInt(1);
                }
            }

            try (PreparedStatement psDet = cn.prepareStatement(insDet);
                 CallableStatement csStock = cn.prepareCall(upsertStock);
                 PreparedStatement psKxOut = cn.prepareStatement(kxOut);
                 PreparedStatement psKxIn  = cn.prepareStatement(kxIn)) {

                for (Det d : detalles) {
                    // detalle
                    psDet.setInt(1, idTransf);
                    psDet.setInt(2, d.idArticulo);
                    if (d.idLote == null) psDet.setNull(3, Types.INTEGER); else psDet.setInt(3, d.idLote);
                    psDet.setBigDecimal(4, d.cantidad);
                    psDet.executeUpdate();

                    // stock origen (-)
                    csStock.setInt(1, d.idArticulo);
                    csStock.setInt(2, idAlmOrigen);
                    if (d.idLote == null) csStock.setNull(3, Types.INTEGER); else csStock.setInt(3, d.idLote);
                    csStock.setBigDecimal(4, d.cantidad.negate());
                    csStock.execute();

                    // kardex OUT
                    psKxOut.setInt(1, d.idArticulo);
                    if (d.idLote == null) psKxOut.setNull(2, Types.INTEGER); else psKxOut.setInt(2, d.idLote);
                    psKxOut.setInt(3, idAlmOrigen);
                    psKxOut.setString(4, docSerie);
                    psKxOut.setString(5, docNumero);
                    psKxOut.setString(6, "TRANSF " + idTransf);
                    psKxOut.setBigDecimal(7, d.cantidad);  // out
                    psKxOut.executeUpdate();

                    // stock destino (+)
                    csStock.setInt(1, d.idArticulo);
                    csStock.setInt(2, idAlmDestino);
                    if (d.idLote == null) csStock.setNull(3, Types.INTEGER); else csStock.setInt(3, d.idLote);
                    csStock.setBigDecimal(4, d.cantidad);
                    csStock.execute();

                    // kardex IN
                    psKxIn.setInt(1, d.idArticulo);
                    if (d.idLote == null) psKxIn.setNull(2, Types.INTEGER); else psKxIn.setInt(2, d.idLote);
                    psKxIn.setInt(3, idAlmDestino);
                    psKxIn.setString(4, docSerie);
                    psKxIn.setString(5, docNumero);
                    psKxIn.setString(6, "TRANSF " + idTransf);
                    psKxIn.setBigDecimal(7, d.cantidad);   // in
                    psKxIn.executeUpdate();
                }
            }

            cn.commit();
            return idTransf;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error registrando transferencia", e);
        }
    }
}
