package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.billing.BillingModels.InvoiceRow;
import model.fee.FeeModels.Detail;
import model.fee.FeeModels.Line;
import service.export.ExportException;
import service.export.InvoicePdfService;
import service.export.PrintService;
import service.export.TableExcelExportService;
import view.component.MoneyFormat;
import view.component.UIStyle;

final class InvoiceDetailDialog extends JDialog {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final InvoiceRow invoice;
    private final Detail fee;
    private JTable detailTable;

    InvoiceDetailDialog(Window owner, InvoiceRow invoice, Detail fee) {
        super(owner, "Chi tiết hóa đơn " + invoice.number(), ModalityType.APPLICATION_MODAL);
        this.invoice = invoice;
        this.fee = fee;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(content());
        setMinimumSize(new Dimension(760, 520));
        setSize(980, 680);
        setLocationRelativeTo(owner);
    }

    private JPanel content() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MainFrame.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        body.add(patientCard(), BorderLayout.NORTH);
        body.add(detailTable(), BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(MainFrame.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new javax.swing.BoxLayout(labels, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Chi tiết hóa đơn");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Thông tin thanh toán và các khoản phát sinh · " + invoice.number());
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(0xCBD5E1));
        labels.add(title);
        labels.add(javax.swing.Box.createVerticalStrut(3));
        labels.add(subtitle);
        header.add(labels, BorderLayout.WEST);
        JLabel status = new JLabel(statusLabel(invoice.status()), SwingConstants.CENTER);
        status.setFont(new Font("Segoe UI", Font.BOLD, 12));
        status.setForeground(statusForeground(invoice.status()));
        status.setBackground(statusBackground(invoice.status()));
        status.setOpaque(true);
        status.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        header.add(status, BorderLayout.EAST);
        return header;
    }

    private JPanel patientCard() {
        JPanel card = new JPanel(new BorderLayout(14, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new javax.swing.BoxLayout(identity, javax.swing.BoxLayout.Y_AXIS));
        JLabel section = new JLabel("THÔNG TIN BỆNH NHÂN");
        section.setFont(new Font("Segoe UI", Font.BOLD, 11));
        section.setForeground(UIStyle.PRIMARY);
        JLabel patient = new JLabel(invoice.patientName());
        patient.setFont(new Font("Segoe UI", Font.BOLD, 16));
        patient.setForeground(MainFrame.TEXT);
        JLabel code = new JLabel("Mã BN: " + invoice.patientId() + "   ·   Mã phiếu phí: " + fee.id()
                + "   ·   Ngày lập: " + invoice.issuedAt().format(DATE));
        code.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        code.setForeground(MainFrame.MUTED);
        identity.add(section);
        identity.add(javax.swing.Box.createVerticalStrut(4));
        identity.add(patient);
        identity.add(javax.swing.Box.createVerticalStrut(4));
        identity.add(code);
        JPanel totals = new JPanel(new GridLayout(1, 4, 12, 0));
        totals.setOpaque(false);
        totals.add(total("Tổng trước giảm", fee.gross(), MainFrame.TEXT));
        totals.add(total("Giảm trừ", fee.discount(), UIStyle.WARNING));
        totals.add(total("BHYT chi trả", fee.insurance(), UIStyle.INFO));
        totals.add(total("Bệnh nhân trả", fee.patientPay(), UIStyle.PRIMARY_DARK));
        card.add(identity, BorderLayout.NORTH);
        card.add(totals, BorderLayout.CENTER);
        return card;
    }

    private JPanel total(String label, java.math.BigDecimal amount, Color color) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel name = new JLabel(label);
        name.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        name.setForeground(MainFrame.MUTED);
        JLabel value = new JLabel(money(amount));
        value.setFont(new Font("Segoe UI", Font.BOLD, 14));
        value.setForeground(color);
        panel.add(name, BorderLayout.NORTH);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    private JScrollPane detailTable() {
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Loại", "Khoản thu", "Số lượng", "Đơn giá", "Thành tiền", "BHYT"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        for (Line line : fee.lines()) {
            model.addRow(new Object[]{typeLabel(line.type()), line.description(), quantity(line.quantity()),
                money(line.unitPrice()), money(line.amount()), line.covered() ? "Có" : "Không"});
        }
        detailTable = new JTable(model);
        UIStyle.table(detailTable);
        detailTable.setRowHeight(34);
        detailTable.setAutoCreateRowSorter(true);
        detailTable.setFillsViewportHeight(true);
        detailTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        int[] widths = {110, 360, 90, 130, 140, 80};
        for (int i = 0; i < widths.length; i++) {
            detailTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        detailTable.getColumnModel().getColumn(2).setCellRenderer(new AlignRenderer(SwingConstants.CENTER));
        detailTable.getColumnModel().getColumn(3).setCellRenderer(new AlignRenderer(SwingConstants.RIGHT));
        detailTable.getColumnModel().getColumn(4).setCellRenderer(new AlignRenderer(SwingConstants.RIGHT));
        detailTable.getColumnModel().getColumn(5).setCellRenderer(new AlignRenderer(SwingConstants.CENTER));
        JScrollPane scroll = new JScrollPane(detailTable);
        scroll.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    private JPanel footer() {
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, MainFrame.BORDER),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)));
        JLabel note = new JLabel("Phiếu phí " + fee.id() + " · " + statusLabel(invoice.status()));
        note.setForeground(MainFrame.MUTED);
        footer.add(note, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton close = new JButton("Đóng");
        JButton excel = new JButton("Excel");
        JButton pdf = new JButton("PDF");
        JButton print = new JButton("In");
        UIStyle.secondaryButton(close);
        UIStyle.successButton(excel);
        UIStyle.dangerButton(pdf);
        UIStyle.lightInfoButton(print);
        UIStyle.compactButton(close, 36);
        UIStyle.compactButton(excel, 36);
        UIStyle.compactButton(pdf, 36);
        UIStyle.compactButton(print, 36);
        close.addActionListener(e -> dispose());
        excel.addActionListener(e -> TableExcelExportService.export(this,
                "Chi tiết hóa đơn " + invoice.number(), "chi-tiet-hoa-don-" + invoice.number(), detailTable));
        pdf.addActionListener(e -> exportPdf());
        print.addActionListener(e -> printInvoice());
        actions.add(close);
        actions.add(excel);
        actions.add(pdf);
        actions.add(print);
        footer.add(actions, BorderLayout.EAST);
        getRootPane().setDefaultButton(close);
        return footer;
    }

    private void exportPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("hoa-don-" + invoice.number() + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path target = chooser.getSelectedFile().toPath();
        if (!target.toString().toLowerCase().endsWith(".pdf")) target = target.resolveSibling(target.getFileName() + ".pdf");
        try {
            new InvoicePdfService().export(invoice, fee, target);
            UIStyle.showSuccess(this, "Đã xuất PDF: " + target.getFileName());
        } catch (ExportException e) {
            UIStyle.showError(this, "Không thể xuất PDF: " + e.getMessage());
        }
    }

    private void printInvoice() {
        javax.swing.JTextArea area = new javax.swing.JTextArea(text());
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        try { new PrintService().print(area); }
        catch (PrinterException e) { UIStyle.showError(this, "Không thể in hóa đơn: " + e.getMessage()); }
    }

    private String text() {
        StringBuilder text = new StringBuilder("HÓA ĐƠN\n==============================\n");
        text.append("Mã hóa đơn: ").append(invoice.number()).append('\n');
        text.append("Bệnh nhân: ").append(invoice.patientName()).append(" (").append(invoice.patientId()).append(")\n");
        text.append("Chi phí: ").append(money(invoice.total())).append('\n');
        text.append("BHYT khấu trừ: ").append(money(invoice.insurance())).append('\n');
        text.append("Tổng phải thanh toán: ").append(money(invoice.patientPay())).append("\n\nCHI TIẾT\n");
        for (Line line : fee.lines()) text.append("- ").append(line.description()).append(" | ").append(money(line.amount())).append('\n');
        return text.toString();
    }

    private static String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "DaThanhToan" -> "Đã thanh toán";
            case "ChuaThanhToan" -> "Chưa thanh toán";
            case "ThanhToanMotPhan" -> "Thanh toán một phần";
            case "DaHuy" -> "Đã hủy";
            case "DaHoanTien" -> "Đã hoàn tiền";
            default -> status == null || status.isBlank() ? "Chưa xác định" : status;
        };
    }

    private static String typeLabel(String type) {
        return switch (type == null ? "" : type) {
            case "Kham", "KhamBenh", "PhiKham" -> "Khám bệnh";
            case "DichVu", "DichVuYTe" -> "Dịch vụ";
            case "Thuoc", "TienThuoc" -> "Thuốc";
            case "VatTu", "HoaChat" -> "Vật tư / hóa chất";
            default -> type == null || type.isBlank() ? "Khác" : type;
        };
    }

    private static Color statusBackground(String status) {
        return switch (status == null ? "" : status) {
            case "DaThanhToan" -> new Color(0xD9F6E7);
            case "DaHuy", "DaHoanTien" -> new Color(0xFDE2E4);
            default -> new Color(0xFFF0C7);
        };
    }

    private static Color statusForeground(String status) {
        return switch (status == null ? "" : status) {
            case "DaThanhToan" -> new Color(0x11734D);
            case "DaHuy", "DaHoanTien" -> new Color(0xB42335);
            default -> new Color(0x8A5A00);
        };
    }

    private static String money(java.math.BigDecimal value) { return MoneyFormat.format(value); }
    private static String quantity(java.math.BigDecimal value) { return value == null ? "0" : value.stripTrailingZeros().toPlainString(); }

    private static final class AlignRenderer extends DefaultTableCellRenderer {
        AlignRenderer(int alignment) { setHorizontalAlignment(alignment); }
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            return component;
        }
    }
}
