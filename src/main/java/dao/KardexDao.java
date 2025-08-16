package dao;

import db.Db;
import model.KardexRow;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;

public class KardexDao {

    /**
     * Lista movimientos de kardex con filtros opcionales.
     * @param idAlmacen  null = todos
     * @param texto      null/blank = sin filtro; busca por código, descripción, nro_lote y doc (serie/numero)
     * @param desde      null = sin límite inferior; si no es null se toma 00:00:00 del día
     * @param hasta      null = sin límite superior; si no es null se toma 23:59:59.997 del día
     * @param tipo       null o "TODOS" = cualquier tipo; si no, filtra por tipo_mov exacto
     */
    public List<KardexRow> listar(Integer idAlmacen, String texto, LocalDate desde, LocalDate hasta, String tipo) {
        String base = """
            SELECT k.fecha,
                   a.nombre AS almacen,
                   ar.codigo, ar.descripcion,
                   l.nro_lote,
                   k.tipo_mov, k.doc_modulo, k.doc_serie, k.doc_numero,
                   k.cantidad_in, k.cantidad_out, k.costo_unit
            FROM dbo.kardex k
            JOIN dbo.almacen  a  ON a.id_almacen  = k.id_almacen
            JOIN dbo.articulo ar ON ar.id_articulo = k.id_articulo
            LEFT JOIN dbo.lote l ON l.id_lote      = k.id_lote
            WHERE 1=1
            """;

        StringBuilder sb = new StringBuilder(base);
        List<Object> params = new ArrayList<>();

        if (idAlmacen != null) {
            sb.append(" AND k.id_almacen = ?");
            params.add(idAlmacen);
        }
        if (texto != null && !texto.isBlank()) {
            sb.append("""
                AND (
                      ar.codigo LIKE ? OR ar.descripcion LIKE ?
                   OR ISNULL(l.nro_lote,'') LIKE ?
                   OR CONCAT(ISNULL(k.doc_serie,''), '-', ISNULL(k.doc_numero,'')) LIKE ?
                )
                """);
            String like = "%" + texto.trim() + "%";
            params.add(like); params.add(like); params.add(like); params.add(like);
        }
        if (desde != null) {
            sb.append(" AND k.fecha >= ?");
            params.add(desde.atStartOfDay());
        }
        if (hasta != null) {
            sb.append(" AND k.fecha <= ?");
            // Fin del día (SQL Server DATETIME2 aguanta nanos; esto es suficiente para incluir el día completo)
            params.add(hasta.atTime(23, 59, 59, 997_000_000));
        }
        if (tipo != null && !tipo.isBlank() && !"TODOS".equalsIgnoreCase(tipo)) {
            sb.append(" AND k.tipo_mov = ?");
            params.add(tipo);
        }

        sb.append(" ORDER BY k.fecha DESC, ar.descripcion");

        List<KardexRow> out = new ArrayList<>();
        try (Connection cn = Db.getConnection();
             PreparedStatement ps = cn.prepareStatement(sb.toString())) {

            int idx = 1;
            for (Object p : params) {
                if (p instanceof LocalDateTime ldt) {
                    ps.setTimestamp(idx++, Timestamp.valueOf(ldt));
                } else if (p instanceof Integer i) {
                    ps.setInt(idx++, i);
                } else if (p instanceof String s) {
                    ps.setString(idx++, s);
                } else {
                    ps.setObject(idx++, p);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new KardexRow(
                            rs.getTimestamp("fecha").toLocalDateTime(),
                            rs.getString("almacen"),
                            rs.getString("codigo"),
                            rs.getString("descripcion"),
                            rs.getString("nro_lote"),
                            rs.getString("tipo_mov"),
                            rs.getString("doc_modulo"),
                            rs.getString("doc_serie"),
                            rs.getString("doc_numero"),
                            rs.getBigDecimal("cantidad_in"),
                            rs.getBigDecimal("cantidad_out"),
                            rs.getBigDecimal("costo_unit")
                    ));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error listando kardex", e);
        }
        return out;
    }
}
