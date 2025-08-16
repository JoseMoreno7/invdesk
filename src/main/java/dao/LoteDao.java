package dao;

import db.Db;

import java.sql.*;

public class LoteDao {
    /** Devuelve id_lote; si no existe y nroLote no es vacío, lo crea. */
    public Integer ensureLote(int idArticulo, String nroLote) {
        if (nroLote == null || nroLote.isBlank()) return null;
        String sel = "SELECT id_lote FROM dbo.lote WHERE id_articulo=? AND nro_lote=?";
        String ins = "INSERT INTO dbo.lote(id_articulo, nro_lote) VALUES(?, ?)";
        try (Connection cn = Db.getConnection()) {
            try (PreparedStatement ps = cn.prepareStatement(sel)) {
                ps.setInt(1, idArticulo);
                ps.setString(2, nroLote);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt(1);
                }
            }
            try (PreparedStatement ps = cn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idArticulo);
                ps.setString(2, nroLote);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error ensureLote", e);
        }
        return null;
    }
    public Integer getLoteId(int idArticulo, String nroLote) {
        if (nroLote == null || nroLote.isBlank()) return null;
        String sel = "SELECT id_lote FROM dbo.lote WHERE id_articulo=? AND nro_lote=?";
        try (Connection cn = Db.getConnection();
             PreparedStatement ps = cn.prepareStatement(sel)) {
            ps.setInt(1, idArticulo);
            ps.setString(2, nroLote);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("Error buscando lote", e);
        }
    }

}
