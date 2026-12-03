package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import model.fee.FeeModels.Detail;
import model.fee.FeeModels.Line;
import view.component.UIStyle;
import view.component.MoneyFormat;
import view.component.DocumentActions;

final class FeeDetailDialog extends JDialog {
    FeeDetailDialog(Window owner, Detail detail) {
        super(owner, "Chi tiết phiếu tính phí #" + detail.id(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(content(detail));
        setMinimumSize(new Dimension(720, 500));
        setSize(860, 620);
        setLocationRelativeTo(null);
    }

    private JPanel content(Detail detail) {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(new Color(0xF6F8FA));
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new javax.swing.BoxLayout(heading, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Chi tiết phiếu tính phí");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(MainFrame.TEXT);
        JLabel subtitle = new JLabel("Thông tin thanh toán và các khoản đã phát sinh");
        subtitle.setForeground(MainFrame.MUTED);
        heading.add(title);
        heading.add(javax.swing.Box.createVerticalStrut(4));
        heading.add(subtitle);
        header.add(heading, BorderLayout.WEST);
        JLabel status = new JLabel(statusLabel(detail.status()), SwingConstants.CENTER);
        status.setFont(new Font("Segoe UI", Font.BOLD, 12));
        status.setForeground(Color.WHITE);
        status.setBackground(statusColor(detail.status()));
        status.setOpaque(true);
        status.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        header.add(status, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(patientCard(detail), BorderLayout.NORTH);
        body.add(linesTable(detail), BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        JButton document = new JButton("In / Xuất");
        UIStyle.primaryButton(document);
        document.addActionListener(e -> DocumentActions.open(this, "Phiếu tính phí #" + detail.id(),
                "phieu-tinh-phi-" + detail.id(), documentText(detail)));
        JButton close = new JButton("Đóng");
        UIStyle.secondaryButton(close);
        close.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(document);
        footer.add(close);
        root.add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(close);
        return root;
    }

    private JPanel patientCard(Detail detail) {
        JPanel card = new JPanel(new BorderLayout(14, 0));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIStyle.BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));

        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new javax.swing.BoxLayout(identity, javax.swing.BoxLayout.Y_AXIS));
        JLabel patient = new JLabel(detail.patientName());
        patient.setFont(new Font("Segoe UI", Font.BOLD, 15));
        patient.setForeground(MainFrame.TEXT);
        JLabel code = new JLabel("Mã bệnh nhân: " + detail.patientId()
                + "   ·   Mã lượt khám: " + detail.visitId());
        code.setForeground(MainFrame.MUTED);
        identity.add(patient);
        identity.add(javax.swing.Box.createVerticalStrut(5));
        identity.add(code);
        card.add(identity, BorderLayout.WEST);

        JPanel totals = new JPanel(new GridLayout(1, 4, 18, 0));
        totals.setOpaque(false);
        totals.add(total("Tổng trước giảm", detail.gross(), MainFrame.TEXT));
        totals.add(total("Giảm trừ", detail.discount(), UIStyle.WARNING));
        totals.add(total("BHYT chi trả", detail.insurance(), UIStyle.INFO));
        totals.add(total("Bệnh nhân trả", detail.patientPay(), UIStyle.PRIMARY_DARK));
        card.add(totals, BorderLayout.CENTER);
        return card;
    }

    private JPanel total(String label, java.math.BigDecimal amount, Color color) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
        JLabel name = new JLabel(label);
        name.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        name.setForeground(MainFrame.MUTED);
        JLabel value = new JLabel(money(amount));
        value.setFont(new Font("Segoe UI", Font.BOLD, 14));
        value.setForeground(color);
        panel.add(name);
        panel.add(javax.swing.Box.createVerticalStrut(4));
        panel.add(value);
        return panel;
    }

    private JScrollPane linesTable(Detail detail) {
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Loại", "Khoản thu", "Số lượng", "Đơn giá", "Thành tiền", "BHYT"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        for (Line line : detail.lines()) {
            model.addRow(new Object[]{line.type(), line.description(), quantity(line.quantity()),
                    money(line.unitPrice()), money(line.amount()),
                    line.covered() ? "Có" : "Không"});
        }
        JTable table = new JTable(model);
        UIStyle.table(table);
        table.setRowHeight(38);
        table.getColumnModel().getColumn(1).setPreferredWidth(280);
        table.getColumnModel().getColumn(4).setPreferredWidth(130);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        scroll.setBackground(Color.WHITE);
        return scroll;
    }

    private static String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "DaThanhToan" -> "Đã thanh toán";
            case "ChuaThanhToan" -> "Chưa thanh toán";
            case "DaHuy" -> "Đã hủy";
            default -> status == null || status.isBlank() ? "Chưa xác định" : status;
        };
    }

    private static Color statusColor(String status) {
        return switch (status == null ? "" : status) {
            case "DaThanhToan" -> UIStyle.SUCCESS;
            case "DaHuy" -> UIStyle.DANGER;
            default -> UIStyle.WARNING;
        };
    }

    private static String quantity(java.math.BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }

    private static String money(java.math.BigDecimal value) {
        return MoneyFormat.format(value);
    }

    private static String documentText(Detail detail) {
        StringBuilder text = new StringBuilder();
        text.append("PHIẾU TÍNH PHÍ\n").append("=".repeat(72)).append('\n');
        text.append("Mã phiếu: ").append(detail.id()).append('\n');
        text.append("Bệnh nhân: ").append(detail.patientName()).append(" (")
                .append(detail.patientId()).append(")\n");
        text.append("Mã lượt khám: ").append(detail.visitId()).append("\n\n");
        text.append("Tổng trước giảm: ").append(money(detail.gross())).append('\n');
        text.append("Giảm trừ: ").append(money(detail.discount())).append('\n');
        text.append("BHYT chi trả: ").append(money(detail.insurance())).append('\n');
        text.append("Bệnh nhân trả: ").append(money(detail.patientPay())).append("\n\n");
        text.append("CHI TIẾT\n");
        for (Line line : detail.lines()) {
            text.append("- ").append(line.description())
                    .append(" | SL: ").append(quantity(line.quantity()))
                    .append(" | Đơn giá: ").append(money(line.unitPrice()))
                    .append(" | Thành tiền: ").append(money(line.amount())).append('\n');
        }
        return text.toString();
    }
}
