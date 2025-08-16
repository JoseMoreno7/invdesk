package dao;

import db.Db;
import model.Almacen;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class AlmacenDao {

    public List<Almacen> listarActivos() {
        String sql = "SELECT id_almacen, nombre FROM dbo.almacen WHERE activo = 1 ORDER BY nombre";
        List<Almacen> out = new ArrayList<>();
        try (Connection cn = Db.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Almacen(rs.getInt(1), rs.getString(2)));
            }
        } catch (Exception e) {
            throw new RuntimeException("Error listando almacenes", e);
        }
        return out;
    }
}
