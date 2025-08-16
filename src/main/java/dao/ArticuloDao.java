package dao;

import db.Db;
import model.Articulo;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;

public class ArticuloDao {
    public List<Articulo> listarActivos() {
        String sql = """
            SELECT id_articulo, codigo, descripcion, ISNULL(costo_std,0) AS costo_std
            FROM dbo.articulo
            WHERE activo = 1
            ORDER BY descripcion
            """;
        List<Articulo> out = new ArrayList<>();
        try (Connection cn = Db.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Articulo(
                        rs.getInt("id_articulo"),
                        rs.getString("codigo"),
                        rs.getString("descripcion"),
                        rs.getBigDecimal("costo_std")
                ));
            }
        } catch (Exception e) {
            throw new RuntimeException("Error listando artículos", e);
        }
        return out;
    }
}
