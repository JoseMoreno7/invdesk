package dao;

import db.Db;
import model.Proveedor;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProveedorDao {
    public List<Proveedor> listar() {
        String sql = """
            SELECT p.id_proveedor,
                   COALESCE(pe.razon_social, CONCAT(ISNULL(pe.nombres,''),' ',ISNULL(pe.apellidos,''))) AS nombre
            FROM dbo.proveedor p
            JOIN dbo.persona pe ON pe.id_persona = p.id_persona
            ORDER BY nombre
            """;
        List<Proveedor> out = new ArrayList<>();
        try (Connection cn = Db.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Proveedor(rs.getInt(1), rs.getString(2)));
            }
        } catch (Exception e) {
            throw new RuntimeException("Error listando proveedores", e);
        }
        return out;
    }
}
