package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import model.warehouse.WarehouseModels.Receipt;
import model.warehouse.WarehouseModels.ReceiptDetail;
import model.warehouse.WarehouseModels.ReceiptLine;
import model.warehouse.WarehouseModels.ChemicalReceiptLine;
import service.export.ExportException;
import service.export.PrintService;
import service.export.WarehouseReceiptPdfService;
import view.component.MoneyFormat;
import view.component.UIStyle;

final class WarehouseReceiptDialog extends JDialog {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final ReceiptDetail detail;

    WarehouseReceiptDialog(Window owner, ReceiptDetail detail) {
        super(owner, "Chi tiết phiếu kho", ModalityType.APPLICATION_MODAL);
        this.detail = detail;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(content());
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(820, 560));
        setSize(Math.min(1120, Math.max(820, screen.width - 80)), Math.min(720, Math.max(560, screen.height - 80)));
        setLocationRelativeTo(owner);
    }

    private JPanel content() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel body = new ContentPanel();
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        addFullWidth(body, card("01. THÔNG TIN PHIẾU", receiptInfo()), false);
        addFullWidth(body, summaryCards(), true);
        addFullWidth(body, card("02. CHI TIẾT THUỐC", medicineSection()), true);
        JScrollPane scroll = new JScrollPane(body, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UIStyle.PAGE);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        return root;
    }

    private void addFullWidth(JPanel body, java.awt.Component component, boolean gap) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = body.getComponentCount();
        constraints.gridwidth = GridBagConstraints.REMAINDER;
        constraints.weightx = 1.0;
        constraints.weighty = 0.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.insets = new Insets(gap ? 12 : 0, 0, 0, 0);
        body.add(component, constraints);
    }

    private JPanel header() {
        Receipt receipt = detail.receipt();
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 18, 10, 18));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel((isInbound() ? "Chi tiết phiếu nhập kho" : "Chi tiết phiếu xuất kho")
                + " · " + safe(receipt.number()));
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Thông tin hàng hóa, đối tác và giá trị của phiếu kho");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(205, 218, 232));
        labels.add(title);
        labels.add(Box.createVerticalStrut(4));
        labels.add(subtitle);
        header.add(labels, BorderLayout.CENTER);
        JLabel icon = new JLabel(isInbound() ? "↓" : "↑");
        icon.setFont(new Font("Segoe UI Symbol", Font.BOLD, 26));
        icon.setForeground(new Color(0x8FE5DF));
        header.add(icon, BorderLayout.EAST);
        return header;
    }

    private JPanel receiptInfo() {
        Receipt r = detail.receipt();
        JPanel wrapper = new JPanel(new BorderLayout(0, 8));
        wrapper.setOpaque(false);
        JPanel fields = new JPanel(new GridLayout(2, 3, 18, 10));
        fields.setOpaque(false);
        fields.add(info("Số phiếu", safe(r.number())));
        fields.add(info("Ngày tạo", r.date() == null ? "Chưa cập nhật" : DATE.format(r.date())));
        fields.add(info("Loại phiếu", isInbound() ? "Nhập kho" : "Xuất kho"));
        fields.add(info("Người lập", safe(r.employeeName())));
        fields.add(info(isInbound() ? "Nhà cung cấp" : "Người nhận", safe(r.counterparty())));
        fields.add(info("Trạng thái", statusLabel(r.status())));
        wrapper.add(fields, BorderLayout.NORTH);
        if (r.prescriptionId() != null) {
            JLabel note = new JLabel("Liên kết đơn thuốc #" + r.prescriptionId());
            note.setForeground(UIStyle.MUTED);
            wrapper.add(note, BorderLayout.SOUTH);
        }
        return wrapper;
    }

    private JPanel info(String label, String value) {
        JPanel panel = new JPanel(new BorderLayout(0, 3));
        panel.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(new Font("Segoe UI", Font.BOLD, 11));
        caption.setForeground(UIStyle.PRIMARY);
        JLabel text = new JLabel("<html>" + escape(value) + "</html>");
        text.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        text.setForeground(UIStyle.TEXT);
        text.setToolTipText(value);
        panel.add(caption, BorderLayout.NORTH);
        panel.add(text, BorderLayout.CENTER);
        return panel;
    }

    private JPanel summaryCards() {
        Receipt r = detail.receipt();
        JPanel cards = new JPanel(new GridLayout(1, 3, 10, 0));
        cards.setOpaque(false);
        cards.setLayout(new GridLayout(1, 2, 10, 0));
        cards.add(summaryCard("Số dòng thuốc", Long.toString(r.medicineLineCount())));
        cards.add(summaryCard("Tổng tiền", money(r.total())));
        return cards;
    }

    private JPanel summaryCard(String label, String value) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        JLabel title = new JLabel(label);
        title.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        title.setForeground(UIStyle.MUTED);
        JLabel amount = new JLabel(value);
        amount.setFont(new Font("Segoe UI", Font.BOLD, 16));
        amount.setForeground(UIStyle.PRIMARY_DARK);
        card.add(title, BorderLayout.NORTH);
        card.add(amount, BorderLayout.CENTER);
        return card;
    }

    private JTabbedPane detailTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Thuốc (" + detail.medicineLines().size() + ")", medicineSection());
        tabs.addTab("Hóa chất (" + detail.chemicalLines().size() + ")", chemicalSection());
        return tabs;
    }

    private JPanel chemicalSection() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Mã hóa chất", "Tên hóa chất", "Số lô", "Số lượng", "Đơn giá", "Thành tiền"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        for (ChemicalReceiptLine line : detail.chemicalLines()) {
            model.addRow(new Object[]{line.chemicalId(), line.chemicalName(), line.batchNumber(),
                    number(line.quantity()), money(line.unitCost()), money(line.lineTotal())});
        }
        JTable table = new JTable(model);
        UIStyle.table(table);
        table.setRowHeight(34);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        int[] widths = {120, 260, 150, 110, 140, 150};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        tableScroll.setPreferredSize(new Dimension(0, tableHeight(model.getRowCount())));
        panel.add(tableScroll, BorderLayout.CENTER);
        BigDecimal total = detail.chemicalLines().stream().map(ChemicalReceiptLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        JLabel subtotal = new JLabel("Tạm tính hóa chất: " + money(total));
        subtotal.setFont(new Font("Segoe UI", Font.BOLD, 12));
        subtotal.setForeground(UIStyle.PRIMARY_DARK);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(subtotal, BorderLayout.EAST);
        if (detail.chemicalLines().isEmpty()) {
            JLabel empty = new JLabel("Chưa có chi tiết hóa chất cho phiếu này.");
            empty.setForeground(UIStyle.MUTED);
            footer.add(empty, BorderLayout.WEST);
        }
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private int tableHeight(int rowCount) {
        return Math.min(260, Math.max(90, 42 + rowCount * 34));
    }

    private JPanel medicineSection() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Mã thuốc", "Tên thuốc", "Số lô", "Số lượng", "Đơn giá", "Thành tiền"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        for (ReceiptLine line : detail.medicineLines()) {
            model.addRow(new Object[]{line.medicineId(), line.medicineName(), line.batchNumber(),
                    number(line.quantity()), money(line.unitCost()), money(line.lineTotal())});
        }
        JTable table = new JTable(model);
        UIStyle.table(table);
        table.setRowHeight(34);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(110);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(140);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getColumnModel().getColumn(4).setPreferredWidth(140);
        table.getColumnModel().getColumn(5).setPreferredWidth(150);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        tableScroll.setPreferredSize(new Dimension(0, tableHeight(model.getRowCount())));
        panel.add(tableScroll, BorderLayout.CENTER);
        BigDecimal detailTotal = detail.medicineLines().stream().map(ReceiptLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        JPanel totals = new JPanel(new BorderLayout());
        totals.setOpaque(false);
        JLabel subtotal = new JLabel("Tạm tính thuốc: " + money(detailTotal));
        subtotal.setFont(new Font("Segoe UI", Font.BOLD, 12));
        subtotal.setForeground(UIStyle.PRIMARY_DARK);
        totals.add(subtotal, BorderLayout.EAST);
        JPanel notes = new JPanel();
        notes.setOpaque(false);
        notes.setLayout(new BoxLayout(notes, BoxLayout.Y_AXIS));
        if (detailTotal.compareTo(detail.receipt().total() == null ? BigDecimal.ZERO : detail.receipt().total()) != 0) {
            JLabel mismatch = new JLabel("Lưu ý: tổng chi tiết khác tổng tiền trên phiếu; dữ liệu gốc được giữ nguyên.");
            mismatch.setForeground(new Color(0xB54708));
            notes.add(mismatch);
        }
        if (notes.getComponentCount() > 0) totals.add(notes, BorderLayout.WEST);
        panel.add(totals, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel card(String title, java.awt.Component content) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(UIStyle.PRIMARY_DARK);
        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel footer() {
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIStyle.BORDER),
                BorderFactory.createEmptyBorder(9, 18, 10, 18)));
        JLabel hint = new JLabel("Dữ liệu hiển thị lấy từ phiếu kho đã ghi nhận.");
        hint.setForeground(UIStyle.MUTED);
        footer.add(hint, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton close = new JButton("Đóng");
        JButton pdf = new JButton("Xuất PDF");
        JButton print = new JButton("In phiếu");
        UIStyle.secondaryButton(close);
        UIStyle.dangerButton(pdf);
        UIStyle.primaryButton(print);
        UIStyle.compactButton(close);
        UIStyle.compactButton(pdf);
        UIStyle.compactButton(print);
        close.addActionListener(e -> dispose());
        pdf.addActionListener(e -> exportPdf());
        print.addActionListener(e -> printReceipt());
        actions.add(close);
        actions.add(pdf);
        actions.add(print);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void exportPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("phieu-kho-" + detail.receipt().number() + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path path = chooser.getSelectedFile().toPath();
        if (!path.toString().toLowerCase().endsWith(".pdf")) path = path.resolveSibling(path.getFileName() + ".pdf");
        try {
            new WarehouseReceiptPdfService().export(detail, path);
            UIStyle.showSuccess(this, "Đã xuất PDF: " + path.getFileName());
        } catch (ExportException e) {
            UIStyle.showError(this, "Không thể xuất PDF: " + e.getMessage());
        }
    }

    private void printReceipt() {
        JTextArea text = new JTextArea(printText());
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        try {
            new PrintService().print(text);
        } catch (PrinterException e) {
            UIStyle.showError(this, "Không thể in phiếu kho: " + e.getMessage());
        }
    }

    private String printText() {
        Receipt r = detail.receipt();
        StringBuilder text = new StringBuilder("PHIẾU ").append(isInbound() ? "NHẬP KHO" : "XUẤT KHO")
                .append("\n==============================\nSố phiếu: ").append(r.number())
                .append("\nNgày: ").append(r.date() == null ? "—" : DATE.format(r.date()))
                .append("\nNgười lập: ").append(safe(r.employeeName()))
                .append("\nTổng tiền: ").append(money(r.total())).append("\n\nCHI TIẾT THUỐC\n");
        for (ReceiptLine line : detail.medicineLines()) {
            text.append("- ").append(line.medicineName()).append(" | Lô: ").append(line.batchNumber())
                    .append(" | SL: ").append(number(line.quantity())).append(" | Đơn giá: ")
                    .append(money(line.unitCost())).append(" | Thành tiền: ").append(money(line.lineTotal())).append('\n');
        }
        if (!detail.chemicalLines().isEmpty()) {
            text.append("\nCHI TIẾT HÓA CHẤT\n");
            for (ChemicalReceiptLine line : detail.chemicalLines()) {
                text.append("- ").append(line.chemicalName()).append(" | Lô: ").append(line.batchNumber())
                        .append(" | SL: ").append(number(line.quantity())).append(" | Đơn giá: ")
                        .append(money(line.unitCost())).append(" | Thành tiền: ")
                        .append(money(line.lineTotal())).append('\n');
            }
        }
        return text.toString();
    }

    private boolean isInbound() { return "Nhap".equalsIgnoreCase(detail.receipt().kind()); }
    private String statusLabel(String status) {
        if (status == null) return "Chưa cập nhật";
        return switch (status) {
            case "DaXacNhan" -> "Đã xác nhận";
            case "ChoXacNhan", "Nhap" -> "Chờ xác nhận";
            case "DaHuy" -> "Đã hủy";
            default -> status;
        };
    }
    private String money(BigDecimal value) { return MoneyFormat.format(value); }
    private String number(BigDecimal value) { return value == null ? "0" : value.stripTrailingZeros().toPlainString(); }
    private String safe(String value) { return value == null || value.isBlank() ? "Chưa cập nhật" : value; }
    private String escape(String value) { return safe(value).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    private static final class ContentPanel extends JPanel implements javax.swing.Scrollable {
        private ContentPanel() {
            super(new GridBagLayout());
        }

        @Override public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override public boolean getScrollableTracksViewportHeight() {
            return false;
        }

        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(visibleRect.height - 24, 24);
        }
    }
}
