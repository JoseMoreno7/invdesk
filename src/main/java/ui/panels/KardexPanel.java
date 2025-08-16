package ui.panels;

import dao.AlmacenDao;
import dao.KardexDao;
import model.Almacen;
import model.KardexRow;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

public class KardexPanel extends JPanel {

    private final JComboBox<Object> cbAlmacen = new JComboBox<>();
    private final JTextField txtBuscar = new JTextField();         // código/descr/lote/doc
    private final JTextField txtDesde  = new JTextField(10);       // yyyy-MM-dd
    private final JTextField txtHasta  = new JTextField(10);       // yyyy-MM-dd
    private final JComboBox<String> cbTipo = new JComboBox<>(new String[]{
            "TODOS","COMPRA","VENTA","TRANSF_IN","TRANSF_OUT","AJUSTE_IN","AJUSTE_OUT","CANJE_IN","CANJE_OUT"
    });
    private final JButton btnBuscar = new JButton("Buscar");
    private final JButton btnLimpiar = new JButton("Limpiar");

    private final JTable table = new JTable();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Fecha", "Almacén", "Código", "Descripción", "Lote", "Tipo",
                    "In", "Out", "Costo", "Doc"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private final AlmacenDao almacenDao = new AlmacenDao();
    private final KardexDao kardexDao = new KardexDao();
    private final NumberFormat nf = NumberFormat.getNumberInstance(new Locale("es","PE"));
    private final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public KardexPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // Filtros
        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0,0,0,8);
        g.gridy = 0; g.fill = GridBagConstraints.HORIZONTAL;

        cbAlmacen.addItem("Todos los almacenes");
        g.gridx = 0; g.weightx = 0.2; top.add(cbAlmacen, g);

        txtBuscar.setToolTipText("Código / descripción / lote / doc");
        g.gridx = 1; g.weightx = 0.4; top.add(txtBuscar, g);

        cbTipo.setSelectedIndex(0);
        g.gridx = 2; g.weightx = 0.15; top.add(cbTipo, g);

        txtDesde.setToolTipText("Desde (yyyy-MM-dd)");
        txtHasta.setToolTipText("Hasta (yyyy-MM-dd)");
        g.gridx = 3; g.weightx = 0.12; top.add(txtDesde, g);
        g.gridx = 4; g.weightx = 0.12; top.add(txtHasta, g);

        g.gridx = 5; g.weightx = 0;   top.add(btnBuscar, g);
        g.gridx = 6;                  top.add(btnLimpiar, g);

        add(top, BorderLayout.NORTH);

        // Tabla
        table.setModel(model);
        table.setRowHeight(22);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Listeners
        btnBuscar.addActionListener(e -> cargarTabla());
        btnLimpiar.addActionListener(e -> limpiarFiltros());
        txtBuscar.addActionListener(e -> cargarTabla());

        cbAlmacen.addItemListener(e -> {
            if (e.getStateChange() == java.awt.event.ItemEvent.SELECTED) cargarTabla();
        });
        cbTipo.addItemListener(e -> {
            if (e.getStateChange() == java.awt.event.ItemEvent.SELECTED) cargarTabla();
        });

        // Data inicial
        cargarAlmacenes();
        setDefaultDates();
        cargarTabla();
    }

    private void cargarAlmacenes() {
        cbAlmacen.removeAllItems();
        cbAlmacen.addItem("Todos los almacenes");
        for (Almacen a : almacenDao.listarActivos()) cbAlmacen.addItem(a);
        cbAlmacen.setSelectedIndex(0);
    }

    private void setDefaultDates() {
        // Deja últimos 30 días como ayuda
        LocalDate hoy = LocalDate.now();
        txtHasta.setText(hoy.format(DF));
        txtDesde.setText(hoy.minusDays(30).format(DF));
    }

    private void limpiarFiltros() {
        cbAlmacen.setSelectedIndex(0);
        txtBuscar.setText("");
        cbTipo.setSelectedIndex(0);
        setDefaultDates();
        cargarTabla();
    }

    private void cargarTabla() {
        Integer idAlm = null;
        Object sel = cbAlmacen.getSelectedItem();
        if (sel instanceof Almacen a) idAlm = a.getId();

        String texto = txtBuscar.getText();
        String tipo = (String) cbTipo.getSelectedItem();

        LocalDate d = parseDate(txtDesde.getText());
        LocalDate h = parseDate(txtHasta.getText());

        List<KardexRow> rows = kardexDao.listar(idAlm, normalizeText(texto), d, h, tipo);

        model.setRowCount(0);
        for (KardexRow r : rows) {
            String doc = (r.docSerie == null ? "" : r.docSerie) + "-" + (r.docNumero == null ? "" : r.docNumero);
            String lote = (r.nroLote == null || r.nroLote.isBlank()) ? "-" : r.nroLote;
            model.addRow(new Object[]{
                    r.fecha, r.almacen, r.codigo, r.descripcion, lote, r.tipoMov,
                    fmt(r.inQty), fmt(r.outQty), fmt(r.costoUnit), doc
            });
        }
    }

    private String normalizeText(String t) {
        if (t == null) return null;
        t = t.trim();
        if (t.isEmpty() || "*".equals(t) || "%".equals(t)) return "";
        return t;
    }

    private LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDate.parse(s.trim(), DF); }
        catch (DateTimeParseException ex) { return null; }
    }

    private String fmt(BigDecimal n) {
        if (n == null) return "";
        return nf.format(n);
    }
}
