package dao;

import db.Db;
import model.Cliente;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClienteDao {
    public List<Cliente> listar() {
        String sql = """
            SELECT c.id_cliente,
                   COALESCE(pe.razon_social, CONCAT(ISNULL(pe.nombres,''),' ',ISNULL(pe.apellidos,''))) AS nombre
            FROM dbo.cliente c
            JOIN dbo.persona pe ON pe.id_persona = c.id_persona
            ORDER BY nombre
            """;
        List<Cliente> out = new ArrayList<>();
        try (Connection cn = Db.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Cliente(rs.getInt(1), rs.getString(2)));
            }
        } catch (Exception e) {
            throw new RuntimeException("Error listando clientes", e);
        }
        return out;
    }
}
