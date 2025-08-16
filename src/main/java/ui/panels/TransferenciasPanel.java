package ui.panels;

import dao.AlmacenDao;
import dao.ArticuloDao;
import dao.LoteDao;
import dao.StockDao;
import model.Almacen;
import model.Articulo;
import service.TransferenciaService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class TransferenciasPanel extends JPanel {

    private final JComboBox<Almacen> cbOrigen  = new JComboBox<>();
    private final JComboBox<Almacen> cbDestino = new JComboBox<>();
    private final JTextField txtSerie  = new JTextField(6);
    private final JTextField txtNumero = new JTextField(10);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID Art", "Código", "Descripción", "Lote (opcional)", "Cantidad"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return c >= 3; } // lote / cantidad
        @Override public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Integer.class : (columnIndex == 4 ? BigDecimal.class : String.class);
        }
    };
    private final JTable table = new JTable(model);

    private final JButton btnAgregar = new JButton("Agregar ítem");
    private final JButton btnQuitar  = new JButton("Quitar ítem");
    private final JButton btnGuardar = new JButton("Guardar transferencia");

    private final AlmacenDao almacenDao = new AlmacenDao();
    private final ArticuloDao articuloDao = new ArticuloDao();
    private final LoteDao loteDao = new LoteDao();
    private final StockDao stockDao = new StockDao();

    private final TransferenciaService service = new TransferenciaService();

    public TransferenciasPanel() {
        setLayout(new BorderLayout(8,8));
        setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // Header
        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0,0,0,8);
        g.gridy = 0; g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx=0; g.weightx=0; top.add(new JLabel("Origen:"), g);
        g.gridx=1; g.weightx=0.3; top.add(cbOrigen, g);
        g.gridx=2; g.weightx=0; top.add(new JLabel("Destino:"), g);
        g.gridx=3; g.weightx=0.3; top.add(cbDestino, g);
        g.gridx=4; g.weightx=0; top.add(new JLabel("Serie:"), g);
        g.gridx=5; g.weightx=0.1; top.add(txtSerie, g);
        g.gridx=6; g.weightx=0; top.add(new JLabel("Número:"), g);
        g.gridx=7; g.weightx=0.2; top.add(txtNumero, g);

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
        btnAgregar.addActionListener(e -> onAgregar());
        btnQuitar.addActionListener(e -> onQuitar());
        btnGuardar.addActionListener(e -> onGuardar());

        // Data inicial
        cargarCombos();
    }

    private void cargarCombos() {
        cbOrigen.removeAllItems();
        cbDestino.removeAllItems();
        for (Almacen a : almacenDao.listarActivos()) {
            cbOrigen.addItem(a);
            cbDestino.addItem(a);
        }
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
        g.gridx=0; g.gridy=1; dlg.add(new JLabel("Lote (opcional, debe existir):"), g);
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
        Almacen ori = (Almacen) cbOrigen.getSelectedItem();
        Almacen des = (Almacen) cbDestino.getSelectedItem();
        if (ori == null || des == null) {
            JOptionPane.showMessageDialog(this, "Seleccione origen y destino");
            return;
        }
        if (ori.getId() == des.getId()) {
            JOptionPane.showMessageDialog(this, "Origen y destino deben ser distintos");
            return;
        }
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Agregue al menos un ítem");
            return;
        }
        String serie = txtSerie.getText().trim();
        String num   = txtNumero.getText().trim();

        // Validar lotes y stock en ORIGEN, y construir detalles
        List<TransferenciaService.Det> dets = new ArrayList<>();
        for (int i=0; i<model.getRowCount(); i++) {
            int idArt = (Integer) model.getValueAt(i, 0);
            String loteTxt = (String) model.getValueAt(i, 3);
            BigDecimal cant = (BigDecimal) model.getValueAt(i, 4);

            // Lote: debe existir si se indicó (no se crea)
            Integer idLote = loteDao.getLoteId(idArt, loteTxt);
            if (loteTxt != null && !loteTxt.isBlank() && idLote == null) {
                JOptionPane.showMessageDialog(this,
                        "El lote '" + loteTxt + "' no existe para el artículo seleccionado.");
                return;
            }

            // Stock en ORIGEN
            BigDecimal disp = stockDao.obtenerDisponible(ori.getId(), idArt, idLote);
            if (disp.compareTo(cant) < 0) {
                JOptionPane.showMessageDialog(this,
                        "Stock insuficiente en origen.\nDisponible: " + disp + "  Requerido: " + cant);
                return;
            }

            dets.add(new TransferenciaService.Det(idArt, idLote, cant));
        }

        try {
            int idTransf = service.registrarTransferencia(ori.getId(), des.getId(), serie, num, dets);
            JOptionPane.showMessageDialog(this, "Transferencia registrada. ID: " + idTransf);
            // limpiar
            model.setRowCount(0);
            txtSerie.setText(""); txtNumero.setText("");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Fallo", JOptionPane.ERROR_MESSAGE);
        }
    }
}
