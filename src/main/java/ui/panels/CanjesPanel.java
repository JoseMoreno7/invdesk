package ui.panels;

import dao.*;
import model.*;
import service.CanjeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CanjesPanel extends JPanel {

    private final JRadioButton rbSalida  = new JRadioButton("Salida a proveedor", true);
    private final JRadioButton rbEntrada = new JRadioButton("Entrada (devolución)");
    private final JComboBox<Almacen> cbAlmacen = new JComboBox<>();
    private final JComboBox<Proveedor> cbProveedor = new JComboBox<>();
    private final JTextField txtSerie  = new JTextField(6);
    private final JTextField txtNumero = new JTextField(10);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID Art", "Código", "Descripción", "Lote (opcional)", "Cantidad"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return c >= 3; }
        @Override public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Integer.class : (columnIndex == 4 ? BigDecimal.class : String.class);
        }
    };
    private final JTable table = new JTable(model);

    private final JButton btnAgregar = new JButton("Agregar ítem");
    private final JButton btnQuitar  = new JButton("Quitar ítem");
    private final JButton btnGuardar = new JButton("Guardar canje");

    private final AlmacenDao almacenDao = new AlmacenDao();
    private final ProveedorDao proveedorDao = new ProveedorDao();
    private final ArticuloDao articuloDao = new ArticuloDao();
    private final LoteDao loteDao = new LoteDao();
    private final StockDao stockDao = new StockDao();

    private final CanjeService service = new CanjeService();

    public CanjesPanel() {
        setLayout(new BorderLayout(8,8));
        setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // Encabezado
        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0,0,0,8);
        g.gridy = 0; g.fill = GridBagConstraints.HORIZONTAL;

        ButtonGroup bg = new ButtonGroup();
        bg.add(rbSalida); bg.add(rbEntrada);

        g.gridx=0; g.weightx=0; top.add(new JLabel("Tipo:"), g);
        JPanel tipoP = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tipoP.add(rbSalida); tipoP.add(rbEntrada);
        g.gridx=1; g.weightx=0.4; top.add(tipoP, g);

        g.gridx=2; g.weightx=0; top.add(new JLabel("Almacén:"), g);
        g.gridx=3; g.weightx=0.3; top.add(cbAlmacen, g);

        g.gridx=4; g.weightx=0; top.add(new JLabel("Proveedor:"), g);
        g.gridx=5; g.weightx=0.4; top.add(cbProveedor, g);

        g.gridx=0; g.gridy=1; g.weightx=0; top.add(new JLabel("Serie:"), g);
        g.gridx=1; g.weightx=0.2; top.add(txtSerie, g);
        g.gridx=2; g.weightx=0; top.add(new JLabel("Número:"), g);
        g.gridx=3; g.weightx=0.3; top.add(txtNumero, g);

        add(top, BorderLayout.NORTH);

        // Tabla
        table.setRowHeight(22);
        table.getColumnModel().getColumn(0).setPreferredWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(2).setPreferredWidth(250);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Botonera
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottom.add(btnAgregar);
        bottom.add(btnQuitar);
        bottom.add(btnGuardar);
        add(bottom, BorderLayout.SOUTH);

        // Listeners
        rbSalida.addActionListener(e -> cbProveedor.setEnabled(true));
        rbEntrada.addActionListener(e -> cbProveedor.setEnabled(false));
        btnAgregar.addActionListener(e -> onAgregar());
        btnQuitar.addActionListener(e -> onQuitar());
        btnGuardar.addActionListener(e -> onGuardar());

        // Data inicial
        cargarCombos();
        cbProveedor.setEnabled(true); // por defecto SALIDA
    }

    private void cargarCombos() {
        cbAlmacen.removeAllItems();
        almacenDao.listarActivos().forEach(cbAlmacen::addItem);

        cbProveedor.removeAllItems();
        proveedorDao.listar().forEach(cbProveedor::addItem);
    }

    private void onAgregar() {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Agregar ítem", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6,6,6,6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<Articulo> cbArt = new JComboBox<>(articuloDao.listarActivos().toArray(new Articulo[0]));
        JTextField txtLote = new JTextField();
        JSpinner spCant = new JSpinner(new SpinnerNumberModel(1.0, 0.0, 1_000_000.0, 1.0));
        JButton ok = new JButton("Agregar");
        JButton cancel = new JButton("Cancelar");

        g.gridx=0; g.gridy=0; dlg.add(new JLabel("Artículo:"), g);
        g.gridx=1; g.gridy=0; dlg.add(cbArt, g);
        g.gridx=0; g.gridy=1; dlg.add(new JLabel("Lote (opcional):"), g);
        g.gridx=1; g.gridy=1; dlg.add(txtLote, g);
        g.gridx=0; g.gridy=2; dlg.add(new JLabel("Cantidad:"), g);
        g.gridx=1; g.gridy=2; dlg.add(spCant, g);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btns.add(cancel); btns.add(ok);
        g.gridx=0; g.gridy=3; g.gridwidth=2; dlg.add(btns, g);

        ok.addActionListener(ev -> {
            Articulo a = (Articulo) cbArt.getSelectedItem();
            if (a == null) { JOptionPane.showMessageDialog(dlg,"Seleccione artículo"); return; }
            double cant = ((Number)spCant.getValue()).doubleValue();
            if (cant <= 0) { JOptionPane.showMessageDialog(dlg,"Cantidad inválida"); return; }

            model.addRow(new Object[]{
                    a.getId(), a.getCodigo(), a.getDescripcion(),
                    txtLote.getText().trim().isEmpty()? null: txtLote.getText().trim(),
                    BigDecimal.valueOf(cant)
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
        Almacen alm = (Almacen) cbAlmacen.getSelectedItem();
        if (alm == null) { JOptionPane.showMessageDialog(this,"Seleccione almacén"); return; }
        if (model.getRowCount() == 0) { JOptionPane.showMessageDialog(this,"Agregue al menos un ítem"); return; }

        boolean esSalida = rbSalida.isSelected();
        Integer idProv = null;
        if (esSalida) {
            Proveedor p = (Proveedor) cbProveedor.getSelectedItem();
            if (p == null) { JOptionPane.showMessageDialog(this,"Seleccione proveedor destino"); return; }
            idProv = p.getId();
        }

        String serie = txtSerie.getText().trim();
        String numero = txtNumero.getText().trim();

        List<CanjeService.Det> dets = new ArrayList<>();
        for (int i=0; i<model.getRowCount(); i++) {
            int idArt = (Integer) model.getValueAt(i, 0);
            String loteTxt = (String) model.getValueAt(i, 3);
            BigDecimal cant = (BigDecimal) model.getValueAt(i, 4);

            Integer idLote = null;
            if (loteTxt != null && !loteTxt.isBlank()) {
                idLote = loteDao.getLoteId(idArt, loteTxt);
                if (idLote == null) {
                    if (esSalida) {
                        JOptionPane.showMessageDialog(this,
                                "El lote '" + loteTxt + "' no existe para el artículo. No puede salir stock de un lote inexistente.");
                        return;
                    } else {
                        // ENTRADA: permitimos crear el lote nuevo
                        idLote = loteDao.ensureLote(idArt, loteTxt);
                    }
                }
            }

            if (esSalida) {
                BigDecimal disp = stockDao.obtenerDisponible(alm.getId(), idArt, idLote);
                if (disp.compareTo(cant) < 0) {
                    JOptionPane.showMessageDialog(this,
                            "Stock insuficiente.\nDisponible: " + disp + "  Requerido: " + cant);
                    return;
                }
            }

            dets.add(new CanjeService.Det(idArt, idLote, cant));
        }

        try {
            int id = service.registrarCanje(esSalida ? CanjeService.Tipo.SALIDA : CanjeService.Tipo.ENTRADA,
                    alm.getId(), idProv, serie, numero, dets);
            JOptionPane.showMessageDialog(this, "Canje registrado. ID: " + id);
            model.setRowCount(0);
            txtSerie.setText(""); txtNumero.setText("");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Fallo", JOptionPane.ERROR_MESSAGE);
        }
    }
}
