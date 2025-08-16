package dao;

import db.Db;
import model.StockRow;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StockDao {

    // dao/StockDao.java
    public List<StockRow> listar(Integer idAlmacen, String texto) {
        String base = """
        SELECT s.id_almacen, a.nombre AS almacen,
               s.id_articulo, ar.codigo, ar.descripcion,
               s.id_lote, l.nro_lote,
               s.cantidad
        FROM dbo.stock s
        JOIN dbo.almacen  a  ON a.id_almacen  = s.id_almacen
        JOIN dbo.articulo ar ON ar.id_articulo = s.id_articulo
        LEFT JOIN dbo.lote l ON l.id_lote      = s.id_lote
        WHERE 1=1
        """;

        StringBuilder sb = new StringBuilder(base);
        if (idAlmacen != null) sb.append(" AND s.id_almacen = ?");
        if (texto != null && !texto.isBlank())
            sb.append(" AND (ar.codigo LIKE ? OR ar.descripcion LIKE ?)");
        sb.append(" ORDER BY a.nombre, ar.descripcion, l.nro_lote");

        List<StockRow> out = new ArrayList<>();
        try (Connection cn = Db.getConnection();
             PreparedStatement ps = cn.prepareStatement(sb.toString())) {

            int idx = 1;
            if (idAlmacen != null) ps.setInt(idx++, idAlmacen);
            if (texto != null && !texto.isBlank()) {
                String like = "%" + texto.trim() + "%";
                ps.setString(idx++, like);
                ps.setString(idx++, like);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idAlm = rs.getInt("id_almacen");
                    String alm = rs.getString("almacen");
                    int idArt = rs.getInt("id_articulo");
                    String cod = rs.getString("codigo");
                    String desc = rs.getString("descripcion");
                    int idLote = rs.getInt("id_lote");
                    Integer idLoteObj = rs.wasNull() ? null : idLote;
                    String nro = rs.getString("nro_lote");
                    BigDecimal qty = rs.getBigDecimal("cantidad");

                    out.add(new StockRow(idAlm, alm, idArt, cod, desc, idLoteObj, nro, qty));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error listando stock", e);
        }
        return out;
    }
    public java.math.BigDecimal obtenerDisponible(int idAlmacen, int idArticulo, Integer idLote) {
        String sql = """
        SELECT cantidad
        FROM dbo.stock
        WHERE id_almacen=? AND id_articulo=? AND
              ( (id_lote IS NULL AND ? IS NULL) OR (id_lote = ?) )
        """;
        try (Connection cn = Db.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idAlmacen);
            ps.setInt(2, idArticulo);
            if (idLote == null) { ps.setNull(3, java.sql.Types.INTEGER); ps.setNull(4, java.sql.Types.INTEGER); }
            else { ps.setInt(3, idLote); ps.setInt(4, idLote); }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal(1);
                return java.math.BigDecimal.ZERO;
            }
        } catch (Exception e) {
            throw new RuntimeException("Error obteniendo stock disponible", e);
        }
    }

}
