package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import model.serviceorder.ServiceOrderDetail;
import service.export.ExportException;
import service.export.PrintService;
import service.export.ServiceOrderPdfService;

final class ServiceOrderDetailDialog extends JDialog {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color CARD_BACKGROUND = new Color(0xFBFCFD);
    private static final Color CARD_HEADER = new Color(0xF2F6F8);
    private final ServiceOrderDetail detail;
    private final boolean canExport;

    ServiceOrderDetailDialog(Window owner, ServiceOrderDetail detail,
            Runnable onEdit, Runnable onCancel, Runnable onComplete, boolean canExport) {
        super(owner, "Chi tiết chỉ định " + detail.maChiDinh(), ModalityType.APPLICATION_MODAL);
        this.detail = detail;
        this.canExport = canExport;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent(detail, onEdit, onCancel, onComplete));
        setMinimumSize(new Dimension(720, 540));
        setSize(820, 650);
        setLocationRelativeTo(null);
    }

    private JPanel createContent(ServiceOrderDetail detail,
            Runnable onEdit, Runnable onCancel, Runnable onComplete) {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(18, 22, 16, 22));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Chi tiết chỉ định dịch vụ");
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        title.setForeground(MainFrame.TEXT);
        JLabel subtitle = new JLabel("Theo dõi thông tin chỉ định, dịch vụ và kết quả thực hiện");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(MainFrame.MUTED);
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);
        header.add(heading, BorderLayout.WEST);
        header.add(statusBadge(detail.trangThai()), BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(0, 2, 12, 12));
        cards.setOpaque(false);
        cards.add(section("Thông tin chỉ định", new String[][]{
            {"Mã chỉ định", Long.toString(detail.maChiDinh())},
            {"Thời gian chỉ định", dateTime(detail.thoiGianChiDinh())},
            {"Thời gian thực hiện", dateTime(detail.thoiGianThucHien())},
            {"Trạng thái", statusLabel(detail.trangThai())}
        }));
        cards.add(section("Lượt khám / phiếu khám", new String[][]{
            {"Mã lượt khám", Long.toString(detail.maLuotKham())},
            {"Mã phiếu khám", Long.toString(detail.maPhieuKham())},
            {"Trạng thái phiếu", safe(detail.trangThaiPhieuKham())}
        }));
        cards.add(section("Bệnh nhân", new String[][]{
            {"Mã bệnh nhân", safe(detail.maBenhNhan())},
            {"Họ tên", safe(detail.tenBenhNhan())},
            {"Ngày sinh", date(detail.ngaySinh())},
            {"Giới tính", safe(detail.gioiTinh())}
        }));
        cards.add(section("Bác sĩ phụ trách", new String[][]{
            {"Mã nhân viên", safe(detail.maBacSi())},
            {"Họ tên", safe(detail.tenBacSi())},
            {"Chuyên khoa", safe(detail.tenChuyenKhoa())}
        }));
        cards.add(section("Dịch vụ", new String[][]{
            {"Mã dịch vụ", safe(detail.maDichVu())},
            {"Tên dịch vụ", safe(detail.tenDichVu())},
            {"Loại dịch vụ", safe(detail.loaiDichVu())},
            {"Đơn vị tính", safe(detail.donViTinh())},
            {"Người thực hiện", safe(detail.tenNhanVienThucHien())}
        }));
        cards.add(section("Kết quả & thanh toán", new String[][]{
            {"Ghi chú", safe(detail.ghiChu())},
            {"Kết quả", safe(detail.ketQua())},
            {"Tình trạng tính phí", detail.daTinhPhi()
                    ? "Đã có chi tiết phiếu tính phí"
                    : "Chưa có chi tiết phiếu tính phí"}
        }));

        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);

        JButton close = new JButton("Đóng");
        view.component.UIStyle.secondaryButton(close);
        close.addActionListener(event -> dispose());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, MainFrame.BORDER));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        actions.setOpaque(false);
        if (onEdit != null) {
            JButton edit = new JButton("Chỉnh sửa");
            view.component.UIStyle.primaryButton(edit);
            edit.addActionListener(event -> {
                dispose();
                onEdit.run();
            });
            actions.add(edit);
        }
        if (onCancel != null) {
            JButton cancel = new JButton("Hủy chỉ định");
            view.component.UIStyle.dangerButton(cancel);
            cancel.addActionListener(event -> {
                dispose();
                onCancel.run();
            });
            actions.add(cancel);
        }
        if (onComplete != null) {
            JButton complete = new JButton("Hoàn tất");
            view.component.UIStyle.primaryButton(complete);
            complete.addActionListener(event -> {
                dispose();
                onComplete.run();
            });
            actions.add(complete);
        }
        if (canExport) {
            JButton pdf = new JButton("PDF");
            view.component.UIStyle.dangerButton(pdf);
            pdf.addActionListener(event -> exportPdf());
            actions.add(pdf);
            JButton print = new JButton("In");
            view.component.UIStyle.lightInfoButton(print);
            print.addActionListener(event -> printDetail());
            actions.add(print);
        }
        footer.add(actions, BorderLayout.WEST);
        JPanel closePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 10));
        closePanel.setOpaque(false);
        closePanel.add(close);
        footer.add(closePanel, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private void exportPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("chi-tiet-chi-dinh-" + detail.maChiDinh() + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase().endsWith(".pdf")) {
            target = target.resolveSibling(target.getFileName() + ".pdf");
        }
        try {
            new ServiceOrderPdfService().export(detail, target);
            view.component.UIStyle.showSuccess(this, "Đã xuất PDF: " + target.getFileName());
        } catch (ExportException exception) {
            view.component.UIStyle.showError(this, "Không thể xuất PDF: " + exception.getMessage());
        }
    }

    private void printDetail() {
        JTextArea preview = new JTextArea(formatForPrint());
        preview.setFont(new Font("Monospaced", Font.PLAIN, 10));
        preview.setLineWrap(false);
        try {
            new PrintService().print(preview);
        } catch (PrinterException exception) {
            view.component.UIStyle.showError(this, "Không thể in phiếu chỉ định: "
                    + exception.getMessage());
        }
    }

    private String formatForPrint() {
        return "PHÒNG KHÁM THU CÚC\n"
                + "Địa chỉ: Chưa cấu hình\n"
                + "Số điện thoại: Chưa cấu hình\n\n"
                + "PHIẾU CHỈ ĐỊNH DỊCH VỤ\n\n"
                + "Mã lượt khám: " + detail.maLuotKham() + "\n"
                + "Bệnh nhân: " + safe(detail.tenBenhNhan()) + " ("
                + safe(detail.maBenhNhan()) + ")\n"
                + "Ngày sinh: " + date(detail.ngaySinh()) + "\n\n"
                + "DANH SÁCH DỊCH VỤ\n"
                + "Mã dịch vụ: " + safe(detail.maDichVu()) + "\n"
                + "Tên dịch vụ: " + safe(detail.tenDichVu()) + "\n"
                + "Loại dịch vụ: " + safe(detail.loaiDichVu()) + "\n"
                + "Nội dung chỉ định: " + safe(detail.ghiChu()) + "\n"
                + "Bác sĩ chỉ định: " + safe(detail.tenBacSi()) + "\n"
                + "Ngày thực hiện: " + dateTime(detail.thoiGianThucHien()) + "\n\n"
                + "Kết quả: " + safe(detail.ketQua()) + "\n\n"
                + "Bác sĩ chỉ định ký: ____________________________";
    }

    private JPanel section(String titleText, String[][] values) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BACKGROUND);
        card.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));

        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setForeground(MainFrame.TEXT);
        title.setBorder(new EmptyBorder(10, 12, 9, 12));
        title.setOpaque(true);
        title.setBackground(CARD_HEADER);
        card.add(title, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(10, 12, 11, 12));
        for (int index = 0; index < values.length; index++) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = index;
            labelConstraints.weightx = 0;
            labelConstraints.anchor = GridBagConstraints.NORTHWEST;
            labelConstraints.insets = new Insets(0, 0, 7, 12);
            JLabel label = new JLabel(values[index][0]);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            label.setForeground(MainFrame.MUTED);
            body.add(label, labelConstraints);

            GridBagConstraints valueConstraints = new GridBagConstraints();
            valueConstraints.gridx = 1;
            valueConstraints.gridy = index;
            valueConstraints.weightx = 1;
            valueConstraints.fill = GridBagConstraints.HORIZONTAL;
            valueConstraints.anchor = GridBagConstraints.NORTHWEST;
            valueConstraints.insets = new Insets(0, 0, 7, 0);
            JLabel value = new JLabel(values[index][1]);
            value.setFont(new Font("Segoe UI", Font.BOLD, 12));
            value.setForeground(MainFrame.TEXT);
            value.setHorizontalAlignment(SwingConstants.LEFT);
            body.add(value, valueConstraints);
        }
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JLabel statusBadge(String status) {
        JLabel badge = new JLabel(statusLabel(status));
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        badge.setForeground(Color.WHITE);
        badge.setBackground(statusColor(status));
        badge.setOpaque(true);
        badge.setBorder(new EmptyBorder(7, 11, 7, 11));
        return badge;
    }

    private Color statusColor(String status) {
        return switch (status == null ? "" : status) {
            case "HoanTat" -> new Color(0x2E8B68);
            case "DaHuy" -> new Color(0xC44D5A);
            case "DangThucHien" -> new Color(0x3C79B8);
            default -> new Color(0xB4771A);
        };
    }

    private String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "ChoThucHien" -> "Chờ thực hiện";
            case "DangThucHien" -> "Đang thực hiện";
            case "HoanTat" -> "Hoàn tất";
            case "DaHuy" -> "Đã hủy";
            default -> safe(status);
        };
    }

    private String date(LocalDate value) {
        return value == null ? "—" : DATE.format(value);
    }

    private String dateTime(java.time.LocalDateTime value) {
        return value == null ? "—" : DATE_TIME.format(value);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }
}
