package view;

import java.awt.*;
import java.awt.print.PrinterException;
import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.billing.BillingModels.InvoiceRow;
import model.fee.FeeModels.Detail;
import model.fee.FeeModels.Line;
import service.export.ExportException;
import service.export.InvoicePdfService;
import service.export.PrintService;
import view.component.MoneyFormat;
import view.component.UIStyle;

final class InvoiceDetailDialog extends JDialog {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final InvoiceRow invoice;
    private final Detail fee;

    InvoiceDetailDialog(Window owner, InvoiceRow invoice, Detail fee) {
        super(owner, "Chi tiết hóa đơn " + invoice.number(), ModalityType.APPLICATION_MODAL);
        this.invoice = invoice;
        this.fee = fee;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(content());
        setSize(900, 650);
        setLocationRelativeTo(null);
    }

    private JPanel content() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));
        JLabel title = new JLabel("Chi tiết hóa đơn");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(MainFrame.TEXT);
        root.add(title, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(info(), BorderLayout.NORTH);
        body.add(lines(), BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton pdf = new JButton("PDF");
        UIStyle.dangerButton(pdf);
        pdf.addActionListener(e -> exportPdf());
        JButton print = new JButton("In");
        UIStyle.lightInfoButton(print);
        print.addActionListener(e -> printInvoice());
        JButton close = new JButton("Đóng");
        UIStyle.secondaryButton(close);
        close.addActionListener(e -> dispose());
        actions.add(pdf);
        actions.add(print);
        actions.add(close);
        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private JPanel info() {
        JPanel panel = new JPanel(new GridLayout(0, 4, 10, 8));
        panel.setBackground(new Color(0xF5F8FA));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        add(panel, "Mã hóa đơn", invoice.number());
        add(panel, "Mã phiếu phí", Long.toString(invoice.feeId()));
        add(panel, "Mã bệnh nhân", invoice.patientId());
        add(panel, "Bệnh nhân", invoice.patientName());
        add(panel, "Ngày lập", invoice.issuedAt().format(DATE));
        add(panel, "Chi phí khám/dịch vụ/thuốc", money(invoice.total()));
        add(panel, "Khấu trừ BHYT", money(invoice.insurance()));
        add(panel, "Tổng phải thanh toán", money(invoice.patientPay()));
        return panel;
    }

    private void add(JPanel panel, String label, String value) {
        JLabel text = new JLabel("<html><b>" + label + "</b><br>" + safe(value) + "</html>");
        text.setForeground(MainFrame.TEXT);
        panel.add(text);
    }

    private JScrollPane lines() {
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Loại chi phí", "Nội dung", "Số lượng", "Đơn giá", "Thành tiền", "BHYT"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        for (Line line : fee.lines()) {
            model.addRow(new Object[]{line.type(), line.description(), quantity(line.quantity()),
                money(line.unitPrice()), money(line.amount()), line.covered() ? "Có" : "Không"});
        }
        JTable table = new JTable(model);
        UIStyle.table(table);
        table.setRowHeight(36);
        return new JScrollPane(table);
    }

    private void exportPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("hoa-don-" + invoice.number() + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path target = chooser.getSelectedFile().toPath();
        if (!target.toString().toLowerCase().endsWith(".pdf")) target = target.resolveSibling(target.getFileName() + ".pdf");
        try { new InvoicePdfService().export(invoice, fee, target); UIStyle.showSuccess(this, "Đã xuất PDF: " + target.getFileName()); }
        catch (ExportException e) { UIStyle.showError(this, "Không thể xuất PDF: " + e.getMessage()); }
    }

    private void printInvoice() {
        JTextArea area = new JTextArea(text());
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

    private String money(java.math.BigDecimal value) { return MoneyFormat.format(value); }
    private String quantity(java.math.BigDecimal value) { return value == null ? "0" : value.stripTrailingZeros().toPlainString(); }
    private String safe(String value) { return value == null || value.isBlank() ? "Chưa có dữ liệu" : value; }
}
