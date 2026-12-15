package view;

import bus.warehouse.WarehouseBUS;
import bus.warehouse.WarehouseException;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.auth.AuthenticatedSession;
import model.warehouse.WarehouseModels.BatchAllocationPreview;
import model.warehouse.WarehouseModels.CreatedReceipt;
import model.warehouse.WarehouseModels.ExportLinePreview;
import model.warehouse.WarehouseModels.ExportPreview;
import view.component.UIStyle;

final class ExportPreviewDialog extends JDialog {
    private static final Logger LOGGER = Logger.getLogger(ExportPreviewDialog.class.getName());
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final AuthenticatedSession session;
    private final WarehouseBUS warehouseBUS;
    private final ExportPreview preview;
    private final Consumer<CreatedReceipt> onExported;
    private final JLabel message = new JLabel(" ");
    private final JButton confirmButton = new JButton("Xác nhận xuất thuốc");

    ExportPreviewDialog(Window owner, AuthenticatedSession session, WarehouseBUS warehouseBUS,
            ExportPreview preview, Consumer<CreatedReceipt> onExported) {
        super(owner, "Xem trước cấp phát thuốc", ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.warehouseBUS = warehouseBUS;
        this.preview = preview;
        this.onExported = onExported;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(820, 600));
        setSize(Math.min(1180, Math.max(820, screen.width - 80)), Math.min(760, Math.max(600, screen.height - 80)));
        setLocationRelativeTo(owner);
        getRootPane().setDefaultButton(confirmButton);
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel body = new ContentPanel();
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(14, 18, 14, 18));
        body.setLayout(new GridBagLayout());
        int row = 0;
        row = addFullWidth(body, card("01. THÔNG TIN ĐƠN THUỐC", prescriptionInfo()), row, 0);
        row = addFullWidth(body, inventoryMessage(), row, 10);
        row = addFullWidth(body, summaryCards(), row, 10);
        row = addFullWidth(body, card("02. DANH SÁCH THUỐC CẦN CẤP", requirementsTable()), row, 10);
        addFullWidth(body, card("03. PHÂN BỔ LÔ THUỐC DỰ KIẾN", allocationsTable()), row, 10);
        JScrollPane scroll = new JScrollPane(body, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UIStyle.PAGE);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        return root;
    }

    private int addFullWidth(JPanel parent, java.awt.Component component, int row, int topGap) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.gridwidth = GridBagConstraints.REMAINDER;
        constraints.weightx = 1.0;
        constraints.weighty = 0.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.insets = new Insets(topGap, 0, 0, 0);
        parent.add(component, constraints);
        return row + 1;
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.NAVY);
        header.setBorder(new EmptyBorder(12, 18, 10, 18));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Xem trước cấp phát thuốc");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Kiểm tra tồn kho và phân bổ lô thuốc trước khi xác nhận xuất kho");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(205, 218, 232));
        labels.add(title);
        labels.add(Box.createVerticalStrut(4));
        labels.add(subtitle);
        header.add(labels, BorderLayout.CENTER);
        JLabel icon = new JLabel("▣");
        icon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 24));
        icon.setForeground(new Color(0x8FE5DF));
        header.add(icon, BorderLayout.EAST);
        return header;
    }

    private JPanel prescriptionInfo() {
        JPanel fields = new JPanel(new GridLayout(1, 3, 18, 0));
        fields.setOpaque(false);
        fields.add(info("Mã đơn thuốc", "Đơn #" + preview.prescription().prescriptionId()));
        fields.add(info("Bệnh nhân", safe(preview.prescription().patientName())));
        fields.add(info("Bác sĩ phụ trách", safe(preview.prescription().doctorName())));
        return fields;
    }

    private JPanel info(String label, String value) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(new Font("Segoe UI", Font.BOLD, 11));
        caption.setForeground(UIStyle.PRIMARY);
        JLabel text = new JLabel("<html>" + escape(value) + "</html>");
        text.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        text.setForeground(UIStyle.TEXT);
        p.add(caption, BorderLayout.NORTH);
        p.add(text, BorderLayout.CENTER);
        return p;
    }

    private JPanel inventoryMessage() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBackground(preview.canFulfill() ? new Color(0xE8F7EF) : new Color(0xFFF0F0));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(preview.canFulfill() ? new Color(0xA8D9BE) : new Color(0xF0B5B5)),
                new EmptyBorder(9, 12, 9, 12)));
        JLabel title = new JLabel(preview.canFulfill() ? "Đủ tồn kho" : "Không đủ tồn kho");
        title.setFont(new Font("Segoe UI", Font.BOLD, 12));
        title.setForeground(preview.canFulfill() ? new Color(0x167647) : new Color(0xB42318));
        String detail = preview.canFulfill()
                ? "Hệ thống sẽ ưu tiên lô gần hết hạn trước (FEFO) và chỉ cập nhật tồn kho sau khi xác nhận."
                : "Một hoặc nhiều thuốc không đủ số lượng khả dụng. Không thể xác nhận phiếu xuất này.";
        JLabel text = new JLabel(detail);
        text.setForeground(UIStyle.TEXT);
        panel.add(title, BorderLayout.WEST);
        panel.add(text, BorderLayout.CENTER);
        return panel;
    }

    private JPanel summaryCards() {
        JPanel cards = new JPanel(new GridLayout(1, 3, 10, 0));
        cards.setOpaque(false);
        BigDecimal required = preview.lines().stream().map(ExportLinePreview::prescribedQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal available = preview.lines().stream().map(ExportLinePreview::availableQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        cards.add(summaryCard("Số loại thuốc", Integer.toString(preview.lines().size())));
        cards.add(summaryCard("Tổng số lượng cần cấp", number(required)));
        cards.add(summaryCard("Đáp ứng tồn kho", preview.canFulfill() ? "Đủ" : number(available) + " / " + number(required)));
        return cards;
    }

    private JPanel summaryCard(String label, String value) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(9, 12, 9, 12)));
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

    private JPanel requirementsTable() {
        DefaultTableModel model = model("Mã thuốc", "Tên thuốc", "Cần cấp", "Khả dụng", "Trạng thái");
        for (ExportLinePreview line : preview.lines()) {
            model.addRow(new Object[]{line.medicineId(), line.medicineName(), number(line.prescribedQuantity()),
                    number(line.availableQuantity()), line.availableQuantity().compareTo(line.prescribedQuantity()) >= 0 ? "Đủ tồn kho" : "Thiếu tồn kho"});
        }
        JTable table = table(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(110);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getColumnModel().getColumn(4).setPreferredWidth(140);
        return tablePanel(table, 120);
    }

    private JPanel allocationsTable() {
        DefaultTableModel model = model("Tên thuốc", "Số lô", "Hạn sử dụng", "Tồn lô hiện tại", "Phân bổ", "Tồn dự kiến");
        for (ExportLinePreview line : preview.lines()) {
            BigDecimal remaining = line.prescribedQuantity();
            for (BatchAllocationPreview batch : line.batches()) {
                BigDecimal allocated = remaining.min(batch.availableQuantity());
                if (allocated.signum() <= 0) continue;
                remaining = remaining.subtract(allocated);
                model.addRow(new Object[]{line.medicineName(), batch.batchNumber(), date(batch.expiryDate()),
                        number(batch.availableQuantity()), number(allocated), number(batch.availableQuantity().subtract(allocated))});
            }
        }
        JTable table = table(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(250);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);
        table.getColumnModel().getColumn(5).setPreferredWidth(140);
        return tablePanel(table, 150);
    }

    private JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        UIStyle.table(table);
        table.setRowHeight(34);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        return table;
    }

    private JPanel tablePanel(JTable table, int height) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        scroll.setPreferredSize(new Dimension(0, height));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private JPanel card(String title, java.awt.Component content) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(12, 14, 12, 14)));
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
                new EmptyBorder(9, 18, 10, 18)));
        message.setForeground(UIStyle.MUTED);
        message.setText("Tồn kho chỉ được cập nhật sau khi xác nhận xuất thuốc.");
        footer.add(message, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton close = new JButton("Đóng");
        UIStyle.secondaryButton(close);
        UIStyle.compactButton(close);
        UIStyle.primaryButton(confirmButton);
        UIStyle.compactButton(confirmButton);
        confirmButton.setEnabled(preview.canFulfill() && session.hasPermission("KHO_XUAT"));
        close.addActionListener(e -> dispose());
        confirmButton.addActionListener(e -> confirmExport());
        actions.add(close);
        actions.add(confirmButton);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void confirmExport() {
        if (confirmButton.isEnabled() == false) return;
        int choice = JOptionPane.showConfirmDialog(this,
                "Xác nhận trừ tồn theo các lô FEFO và chuyển đơn sang trạng thái đã cấp phát?",
                "Xác nhận xuất thuốc", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        confirmButton.setEnabled(false);
        message.setForeground(UIStyle.MUTED);
        message.setText("Đang khóa đơn, phân bổ lô và cập nhật tồn kho...");
        new SwingWorker<CreatedReceipt, Void>() {
            @Override protected CreatedReceipt doInBackground() throws WarehouseException {
                return warehouseBUS.exportPrescription(session, preview.prescription().prescriptionId());
            }
            @Override protected void done() {
                try {
                    CreatedReceipt receipt = get();
                    JOptionPane.showMessageDialog(ExportPreviewDialog.this, "Đã xác nhận phiếu xuất " + receipt.number() + ".",
                            "Xuất thuốc thành công", JOptionPane.INFORMATION_MESSAGE);
                    onExported.accept(receipt);
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); showError(e);
                } catch (ExecutionException e) { showError(e.getCause()); }
                finally { confirmButton.setEnabled(preview.canFulfill() && session.hasPermission("KHO_XUAT")); }
            }
        }.execute();
    }

    private void showError(Throwable error) {
        LOGGER.log(Level.SEVERE, "Không thể xuất thuốc theo đơn.", error);
        String text = error == null || error.getMessage() == null ? "Tồn kho có thể đã thay đổi. Vui lòng tải lại bản xem trước." : error.getMessage();
        message.setForeground(new Color(0xB42318));
        message.setText(text);
        JOptionPane.showMessageDialog(this, text, "Không thể xuất thuốc", JOptionPane.ERROR_MESSAGE);
    }

    private String number(BigDecimal value) { return value == null ? "0" : value.stripTrailingZeros().toPlainString(); }
    private String date(LocalDate value) { return value == null ? "—" : DATE.format(value); }
    private String safe(String value) { return value == null || value.isBlank() ? "Chưa cập nhật" : value; }
    private String escape(String value) { return safe(value).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    private static final class ContentPanel extends JPanel implements Scrollable {
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return orientation == javax.swing.SwingConstants.VERTICAL ? visibleRect.height - 16 : visibleRect.width - 16;
        }
    }
}
