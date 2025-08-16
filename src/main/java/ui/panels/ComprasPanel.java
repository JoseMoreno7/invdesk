package ui.panels;

import dao.AlmacenDao;
import dao.ArticuloDao;
import dao.LoteDao;
import dao.ProveedorDao;
import model.Almacen;
import model.Articulo;
import model.Proveedor;
import service.CompraService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ComprasPanel extends JPanel {

    private final JComboBox<Proveedor> cbProveedor = new JComboBox<>();
    private final JComboBox<Almacen>  cbAlmacen   = new JComboBox<>();
    private final JTextField txtSerie  = new JTextField(6);
    private final JTextField txtNumero = new JTextField(10);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID Art", "Código", "Descripción", "Lote (opcional)", "Cantidad", "Costo Unit"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return c >= 3; } // lote/cantidad/costo editables
        @Override public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0 -> Integer.class;
                case 4, 5 -> BigDecimal.class;
                default -> String.class;
            };
        }
    };
    private final JTable table = new JTable(model);

    private final JButton btnAgregar = new JButton("Agregar ítem");
    private final JButton btnQuitar  = new JButton("Quitar ítem");
    private final JButton btnGuardar = new JButton("Guardar compra");

    private final ProveedorDao proveedorDao = new ProveedorDao();
    private final AlmacenDao almacenDao     = new AlmacenDao();
    private final ArticuloDao articuloDao   = new ArticuloDao();
    private final LoteDao loteDao           = new LoteDao();

    private final CompraService compraService = new CompraService();

    public ComprasPanel() {
        setLayout(new BorderLayout(8,8));
        setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // Header
        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0,0,0,8);
        g.gridy = 0; g.fill = GridBagConstraints.HORIZONTAL;

        cbProveedor.setPrototypeDisplayValue(new Proveedor(0,"xxxxxxxxxxxxxxxxxxxxxxxxxxxx"));
        cbAlmacen.setPrototypeDisplayValue(new Almacen(0,"xxxxxxxxxxxxxxxx"));

        g.gridx=0; g.weightx=0; top.add(new JLabel("Proveedor:"), g);
        g.gridx=1; g.weightx=0.5; top.add(cbProveedor, g);
        g.gridx=2; g.weightx=0; top.add(new JLabel("Almacén:"), g);
        g.gridx=3; g.weightx=0.3; top.add(cbAlmacen, g);
        g.gridx=4; g.weightx=0; top.add(new JLabel("Serie:"), g);
        g.gridx=5; g.weightx=0.1; top.add(txtSerie, g);
        g.gridx=6; g.weightx=0; top.add(new JLabel("Número:"), g);
        g.gridx=7; g.weightx=0.2; top.add(txtNumero, g);

        add(top, BorderLayout.NORTH);

        // Tabla
        table.setRowHeight(22);
        table.getColumnModel().getColumn(0).setPreferredWidth(60);  // id
        table.getColumnModel().getColumn(1).setPreferredWidth(100); // codigo
        table.getColumnModel().getColumn(2).setPreferredWidth(250); // descr
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Botonera
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottom.add(btnAgregar);
        bottom.add(btnQuitar);
        bottom.add(btnGuardar);
        add(bottom, BorderLayout.SOUTH);

        // Listeners
        btnAgregar.addActionListener(e -> onAgregar());
        btnQuitar.addActionListener(e -> onQuitar());
        btnGuardar.addActionListener(e -> onGuardar());

        // Datos iniciales
        cargarCombos();
    }

    private void cargarCombos() {
        cbProveedor.removeAllItems();
        for (Proveedor p : proveedorDao.listar()) cbProveedor.addItem(p);

        cbAlmacen.removeAllItems();
        for (Almacen a : almacenDao.listarActivos()) cbAlmacen.addItem(a);
    }

    private void onAgregar() {
        // dialogo simple para seleccionar artículo y cantidades
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Agregar ítem", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6,6,6,6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<Articulo> cbArt = new JComboBox<>(articuloDao.listarActivos().toArray(new Articulo[0]));
        JTextField txtLote = new JTextField();
        JSpinner spCant = new JSpinner(new SpinnerNumberModel(1.0, 0.0, 1_000_000.0, 1.0));
        JSpinner spCosto= new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1_000_000.0, 0.1));
        JButton ok = new JButton("Agregar");
        JButton cancel = new JButton("Cancelar");

        g.gridx=0; g.gridy=0; dlg.add(new JLabel("Artículo:"), g);
        g.gridx=1; g.gridy=0; dlg.add(cbArt, g);
        g.gridx=0; g.gridy=1; dlg.add(new JLabel("Lote (opcional):"), g);
        g.gridx=1; g.gridy=1; dlg.add(txtLote, g);
        g.gridx=0; g.gridy=2; dlg.add(new JLabel("Cantidad:"), g);
        g.gridx=1; g.gridy=2; dlg.add(spCant, g);
        g.gridx=0; g.gridy=3; dlg.add(new JLabel("Costo Unit:"), g);
        g.gridx=1; g.gridy=3; dlg.add(spCosto, g);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btns.add(cancel); btns.add(ok);
        g.gridx=0; g.gridy=4; g.gridwidth=2; dlg.add(btns, g);

        // set costo por defecto = costo_std
        cbArt.addActionListener(ev -> {
            Articulo a = (Articulo) cbArt.getSelectedItem();
            if (a != null && a.getCostoStd() != null)
                spCosto.setValue(a.getCostoStd().doubleValue());
        });
        if (cbArt.getItemCount() > 0) cbArt.setSelectedIndex(0);

        ok.addActionListener(ev -> {
            Articulo a = (Articulo) cbArt.getSelectedItem();
            if (a == null) { JOptionPane.showMessageDialog(dlg,"Seleccione artículo"); return; }
            double cant = ((Number)spCant.getValue()).doubleValue();
            double cost = ((Number)spCosto.getValue()).doubleValue();
            if (cant <= 0 || cost < 0) { JOptionPane.showMessageDialog(dlg,"Cant/Costo inválidos"); return; }

            model.addRow(new Object[]{
                    a.getId(), a.getCodigo(), a.getDescripcion(),
                    txtLote.getText().trim().isEmpty()? null: txtLote.getText().trim(),
                    BigDecimal.valueOf(cant),
                    BigDecimal.valueOf(cost)
            });
            dlg.dispose();
        });
        cancel.addActionListener(ev -> dlg.dispose());

        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void onQuitar() {
        int row = table.getSelectedRow();
        if (row >= 0) model.removeRow(table.convertRowIndexToModel(row));
    }

    private void onGuardar() {
        Proveedor prov = (Proveedor) cbProveedor.getSelectedItem();
        Almacen alm    = (Almacen) cbAlmacen.getSelectedItem();
        if (prov == null || alm == null) {
            JOptionPane.showMessageDialog(this, "Seleccione proveedor y almacén");
            return;
        }
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Agregue al menos un ítem");
            return;
        }
        String serie = txtSerie.getText().trim();
        String num   = txtNumero.getText().trim();

        // Resolver lotes (crear si no existen)
        List<CompraService.Det> dets = new ArrayList<>();
        for (int i=0; i<model.getRowCount(); i++) {
            int idArt = (Integer) model.getValueAt(i, 0);
            String loteTxt = (String) model.getValueAt(i, 3);
            BigDecimal cant = (BigDecimal) model.getValueAt(i, 4);
            BigDecimal cost = (BigDecimal) model.getValueAt(i, 5);
            Integer idLote = new LoteDao().ensureLote(idArt, loteTxt); // null si no hay texto
            dets.add(new CompraService.Det(idArt, idLote, cant, cost));
        }

        try {
            int idCompra = compraService.registrarCompra(prov.getId(), alm.getId(), serie, num, dets);
            JOptionPane.showMessageDialog(this, "Compra registrada. ID: " + idCompra);
            // limpiar
            model.setRowCount(0);
            txtSerie.setText(""); txtNumero.setText("");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Fallo", JOptionPane.ERROR_MESSAGE);
        }
    }
}
