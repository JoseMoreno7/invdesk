package ui;

import ui.panels.*;
import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainFrame extends JFrame {

    private final JPanel contentPanel = new JPanel(new CardLayout());
    private final Map<String, JPanel> cards = new LinkedHashMap<>();

    public static final String CARD_COMPRAS       = "COMPRAS";
    public static final String CARD_VENTAS        = "VENTAS";
    public static final String CARD_TRANSFERENCIAS= "TRANSFERENCIAS";
    public static final String CARD_AJUSTES       = "AJUSTES";
    public static final String CARD_CANJES         = "CANJES";
    public static final String CARD_STOCK         = "STOCK";
    public static final String CARD_KARDEX        = "KARDEX";

    public MainFrame() {
        super("InvDesk");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Lado izquierdo: menú vertical
        JPanel left = new JPanel();
        left.setLayout(new GridLayout(0, 1, 8, 8));
        left.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton btnCompras = createNavButton("Compras", CARD_COMPRAS);
        JButton btnVentas  = createNavButton("Ventas",  CARD_VENTAS);
        JButton btnTransf  = createNavButton("Transferencias", CARD_TRANSFERENCIAS);
        JButton btnAjustes  = createNavButton("Ajustes", CARD_AJUSTES);
        JButton btnCanjes  = createNavButton("Canjes",         CARD_CANJES);
        JButton btnStock   = createNavButton("Stock",   CARD_STOCK);
        JButton btnKardex  = createNavButton("Kardex",  CARD_KARDEX);

        left.add(btnCompras);
        left.add(btnVentas);
        left.add(btnTransf);
        left.add(btnAjustes);
        left.add(btnCanjes);
        left.add(btnStock);
        left.add(btnKardex);

        // Centro: CardLayout con los panels
        addCards();

        add(left, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        // Vista inicial
        showCard(CARD_STOCK);
    }

    private JButton createNavButton(String text, String cardName) {
        JButton b = new JButton(text);
        b.addActionListener(e -> showCard(cardName));
        return b;
    }

    private void addCards() {
        // Placeholders por ahora
        cards.put(CARD_COMPRAS,        new ComprasPanel());
        cards.put(CARD_VENTAS,         new VentasPanel());
        cards.put(CARD_TRANSFERENCIAS, new TransferenciasPanel());
        cards.put(CARD_AJUSTES,        new AjustesPanel());
        cards.put(CARD_CANJES,         new CanjesPanel());
        cards.put(CARD_STOCK,          new StockPanel());
        cards.put(CARD_KARDEX,         new KardexPanel());

        for (Map.Entry<String, JPanel> it : cards.entrySet()) {
            contentPanel.add(it.getValue(), it.getKey());
        }
    }

    private void showCard(String cardName) {
        CardLayout cl = (CardLayout) contentPanel.getLayout();
        cl.show(contentPanel, cardName);
    }
}
