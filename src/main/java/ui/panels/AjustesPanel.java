package ui.panels;

import dao.*;
import model.*;
import service.AjusteFisicoService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AjustesPanel extends JPanel {

    private final JComboBox<Almacen> cbAlmacen = new JComboBox<>();
    private final JTextField txtSerie  = new JTextField(6);
    private final JTextField txtNumero = new JTextField(10);
    private final JTextField txtMotivo = new JTextField(30);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID Art", "Código", "Descripción", "Lote (opcional)", "Cantidad (+ ingresa / - sale)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return c >= 3; }
        @Override public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Integer.class : (columnIndex == 4 ? BigDecimal.class : String.class);
        }
    };
    private final JTable table = new JTable(model);

    private final JButton btnAgregar = new JButton("Agregar ítem");
    private final JButton btnQuitar  = new JButton("Quitar ítem");
    private final JButton btnGuardar = new JButton("Guardar ajuste");

    private final AlmacenDao almacenDao = new AlmacenDao();
    private final ArticuloDao articuloDao = new ArticuloDao();
    private final LoteDao loteDao = new LoteDao();
    private final StockDao stockDao = new StockDao();
    private final AjusteFisicoService service = new AjusteFisicoService();

    public AjustesPanel() {
        setLayout(new BorderLayout(8,8));
        setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // Header
        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0,0,0,8);
        g.gridy = 0; g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx=0; g.weightx=0; top.add(new JLabel("Almacén:"), g);
        g.gridx=1; g.weightx=0.3; top.add(cbAlmacen, g);
        g.gridx=2; g.weightx=0; top.add(new JLabel("Serie:"), g);
        g.gridx=3; g.weightx=0.1; top.add(txtSerie, g);
        g.gridx=4; g.weightx=0; top.add(new JLabel("Número:"), g);
        g.gridx=5; g.weightx=0.2; top.add(txtNumero, g);
        g.gridx=0; g.gridy=1; g.weightx=0; top.add(new JLabel("Motivo:"), g);
        g.gridx=1; g.gridy=1; g.gridwidth=5; g.weightx=1; top.add(txtMotivo, g);

        add(top, BorderLayout.NORTH);

        // Tabla
        table.setRowHeight(22);
        table.getColumnModel().getColumn(0).setPreferredWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(2).setPreferredWidth(280);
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

        // Data inicial
        cargarCombos();
    }

    private void cargarCombos() {
        cbAlmacen.removeAllItems();
        for (Almacen a : almacenDao.listarActivos()) cbAlmacen.addItem(a);
    }

    private void onAgregar() {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Agregar ítem", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6,6,6,6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<Articulo> cbArt = new JComboBox<>(articuloDao.listarActivos().toArray(new Articulo[0]));
        JTextField txtLote = new JTextField();
        JSpinner spCantidad = new JSpinner(new SpinnerNumberModel(1.0, -1_000_000.0, 1_000_000.0, 1.0)); // permite negativos
        JButton ok = new JButton("Agregar");
        JButton cancel = new JButton("Cancelar");

        g.gridx=0; g.gridy=0; dlg.add(new JLabel("Artículo:"), g);
        g.gridx=1; g.gridy=0; dlg.add(cbArt, g);
        g.gridx=0; g.gridy=1; dlg.add(new JLabel("Lote (opcional):"), g);
        g.gridx=1; g.gridy=1; dlg.add(txtLote, g);
        g.gridx=0; g.gridy=2; dlg.add(new JLabel("Cantidad (+ ingresa / - sale):"), g);
        g.gridx=1; g.gridy=2; dlg.add(spCantidad, g);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btns.add(cancel); btns.add(ok);
        g.gridx=0; g.gridy=3; g.gridwidth=2; dlg.add(btns, g);

        ok.addActionListener(ev -> {
            Articulo a = (Articulo) cbArt.getSelectedItem();
            if (a == null) { JOptionPane.showMessageDialog(dlg,"Seleccione artículo"); return; }
            double cant = ((Number)spCantidad.getValue()).doubleValue();
            if (cant == 0) { JOptionPane.showMessageDialog(dlg,"La cantidad no puede ser 0"); return; }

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

        String serie = txtSerie.getText().trim();
        String numero = txtNumero.getText().trim();
        String motivo = txtMotivo.getText().trim();

        List<AjusteFisicoService.Det> dets = new ArrayList<>();
        for (int i=0; i<model.getRowCount(); i++) {
            int idArt = (Integer) model.getValueAt(i, 0);
            String loteTxt = (String) model.getValueAt(i, 3);
            BigDecimal diff = (BigDecimal) model.getValueAt(i, 4);

            Integer idLote = null;
            if (loteTxt != null && !loteTxt.isBlank()) {
                idLote = new LoteDao().getLoteId(idArt, loteTxt);
                if (idLote == null) {
                    if (diff.signum() > 0) {
                        // Para IN podemos crear el lote
                        idLote = new LoteDao().ensureLote(idArt, loteTxt);
                    } else {
                        JOptionPane.showMessageDialog(this,
                                "El lote '" + loteTxt + "' no existe para este artículo. No puede salir stock de un lote inexistente.");
                        return;
                    }
                }
            }

            if (diff.signum() < 0) {
                // Validar stock disponible
                BigDecimal disp = stockDao.obtenerDisponible(alm.getId(), idArt, idLote);
                if (disp.compareTo(diff.abs()) < 0) {
                    JOptionPane.showMessageDialog(this,
                            "Stock insuficiente para el ajuste (salida).\nDisponible: " + disp + "  Requerido: " + diff.abs());
                    return;
                }
            }

            dets.add(new AjusteFisicoService.Det(idArt, idLote, diff));
        }

        try {
            int idAjuste = service.registrarAjuste(alm.getId(), motivo, serie, numero, dets);
            JOptionPane.showMessageDialog(this, "Ajuste registrado. ID: " + idAjuste);
            model.setRowCount(0);
            txtSerie.setText(""); txtNumero.setText(""); txtMotivo.setText("");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Fallo", JOptionPane.ERROR_MESSAGE);
        }
    }
}
