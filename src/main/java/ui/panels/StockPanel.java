package ui.panels;

import dao.AlmacenDao;
import dao.StockDao;
import model.Almacen;
import model.StockRow;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ItemEvent;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

// ui/panels/StockPanel.java
public class StockPanel extends JPanel {

    private final JComboBox<Object> cbAlmacen = new JComboBox<>();
    private final JTextField txtBuscar = new JTextField();
    private final JButton btnBuscar = new JButton("Buscar");
    private final JButton btnRefrescar = new JButton("Refrescar");
    private final JTable table = new JTable();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Almacén", "Código", "Descripción", "Lote", "Cantidad"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private final AlmacenDao almacenDao = new AlmacenDao();
    private final StockDao stockDao = new StockDao();
    private final NumberFormat nf = NumberFormat.getNumberInstance(new Locale("es", "PE"));

    public StockPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // Filtros
        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0,0,0,8);
        gbc.gridy = 0;

        gbc.gridx = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 0.25;
        top.add(cbAlmacen, gbc);

        txtBuscar.setToolTipText("Código o descripción");
        gbc.gridx = 1; gbc.weightx = 0.6;
        top.add(txtBuscar, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        top.add(btnBuscar, gbc);

        gbc.gridx = 3;
        top.add(btnRefrescar, gbc);

        add(top, BorderLayout.NORTH);

        // Tabla
        table.setModel(model);
        table.setRowHeight(22);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Listeners
        btnBuscar.addActionListener(e -> cargarTabla());
        btnRefrescar.addActionListener(e -> { txtBuscar.setText(""); cbAlmacen.setSelectedIndex(0); });
        txtBuscar.addActionListener(e -> cargarTabla()); // Enter
        cbAlmacen.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) cargarTabla();
        });

        // Data inicial
        cargarAlmacenes();
        cargarTabla();
    }

    private void cargarAlmacenes() {
        cbAlmacen.removeAllItems();
        cbAlmacen.addItem("Todos los almacenes"); // item 0 -> null
        for (Almacen a : almacenDao.listarActivos()) {
            cbAlmacen.addItem(a); // muestra nombre por toString()
        }
        cbAlmacen.setSelectedIndex(0);
    }

    private void cargarTabla() {
        Integer idAlm = null;
        Object sel = cbAlmacen.getSelectedItem();
        if (sel instanceof Almacen a) idAlm = a.getId();

        String texto = txtBuscar.getText();

        List<StockRow> rows = stockDao.listar(idAlm, texto);

        model.setRowCount(0);
        for (StockRow r : rows) {
            String lote = (r.nroLote == null || r.nroLote.isBlank()) ? "-" : r.nroLote;
            model.addRow(new Object[]{ r.almacen, r.codigo, r.descripcion, lote, nf.format(r.cantidad) });
        }
    }
}