package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import javax.swing.JFileChooser;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;
import model.medicalrecord.MedicalRecordDetail;
import service.export.ExportException;
import service.export.MedicalRecordPdfService;
import service.export.PrintService;

final class MedicalRecordDetailDialog extends JDialog {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final MedicalRecordDetail record;
    private final boolean canExport;

    MedicalRecordDetailDialog(Window owner, MedicalRecordDetail record, Runnable onEdit,
            Runnable onSign, boolean canExport) {
        super(owner, "Chi tiết phiếu khám " + record.maPhieuKham(),
                ModalityType.APPLICATION_MODAL);
        this.record = record;
        this.canExport = canExport;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent(record, onEdit, onSign));
        setMinimumSize(new Dimension(800, 560));
        setSize(900, 620);
        setLocationRelativeTo(null);
    }

    private JPanel createContent(MedicalRecordDetail record, Runnable onEdit, Runnable onSign) {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(new Color(242, 246, 250));
        root.setBorder(new EmptyBorder(0, 0, 0, 0));
        root.add(createHeader(record), BorderLayout.NORTH);

        JPanel summary = new JPanel(new GridLayout(1, 3, 12, 0));
        summary.setOpaque(false);
        summary.setBorder(new EmptyBorder(0, 14, 0, 14));
        summary.add(infoCard("THÔNG TIN PHIẾU KHÁM", "Mã phiếu", "PK" + record.maPhieuKham(),
                "Ngày khám", date(record.thoiGianLap() == null ? null : record.thoiGianLap().toLocalDate())));
        summary.add(infoCard("THÔNG TIN BỆNH NHÂN", "Họ tên", safe(record.tenBenhNhan()),
                "Mã bệnh nhân", safe(record.maBenhNhan())));
        summary.add(infoCard("BÁC SĨ PHỤ TRÁCH", "BS.", safe(record.tenBacSi()),
                "Khoa", safe(record.tenChuyenKhoa())));

        JPanel content = new JPanel();
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(0, 14, 10, 14));
        content.setOpaque(false);
        content.add(vitalsCard(record.dauHieuSinhTon()));
        content.add(javax.swing.Box.createVerticalStrut(10));
        content.add(contentRow(contentCard("02. Lý do khám", record.lyDoKham()),
                contentCard("03. Triệu chứng", record.trieuChung())));
        content.add(javax.swing.Box.createVerticalStrut(10));
        content.add(contentRow(contentCard("04. Kết quả khám lâm sàng", record.ketQuaLamSang()),
                contentCard("05. Chẩn đoán", record.chanDoan())));
        content.add(javax.swing.Box.createVerticalStrut(10));
        content.add(contentCard("06. Hướng điều trị và dặn dò", record.huongDieuTri()));
        JScrollPane scroll = new JScrollPane(content,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setOpaque(false);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(summary, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(4, 0, 0, 0));
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        if (canExport) {
            JButton pdf = new JButton("PDF");
            view.component.UIStyle.dangerButton(pdf);
            pdf.addActionListener(event -> exportPdf());
            actions.add(pdf);
            JButton print = new JButton("In");
            view.component.UIStyle.lightInfoButton(print);
            print.addActionListener(event -> printRecord());
            actions.add(print);
        }
        if (onEdit != null) {
            JButton edit = new JButton("Chỉnh sửa");
            view.component.UIStyle.primaryButton(edit);
            edit.addActionListener(event -> {
                dispose();
                onEdit.run();
            });
            actions.add(edit);
        }
        if (onSign != null) {
            JButton sign = new JButton("Ký phiếu");
            view.component.UIStyle.primaryButton(sign);
            sign.addActionListener(event -> {
                if (javax.swing.JOptionPane.showConfirmDialog(
                        this, "Xác nhận ký phiếu khám? Sau khi ký sẽ không thể chỉnh sửa.",
                        "Ký phiếu khám", javax.swing.JOptionPane.YES_NO_OPTION)
                        != javax.swing.JOptionPane.YES_OPTION) {
                    return;
                }
                dispose();
                onSign.run();
            });
            actions.add(sign);
        }
        JButton close = new JButton("Đóng");
        view.component.UIStyle.secondaryButton(close);
        close.addActionListener(event -> dispose());
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        buttons.setOpaque(false);
        buttons.add(close);
        footer.add(actions, BorderLayout.WEST);
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private JPanel createHeader(MedicalRecordDetail record) {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(MainFrame.NAVY);
        header.setBorder(new EmptyBorder(12, 20, 12, 12));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new javax.swing.BoxLayout(labels, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("CHI TIẾT PHIẾU KHÁM");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        JLabel subtitle = new JLabel("PK" + record.maPhieuKham() + " • Hồ sơ khám bệnh");
        subtitle.setForeground(new Color(190, 215, 226));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        labels.add(title);
        labels.add(javax.swing.Box.createVerticalStrut(4));
        labels.add(subtitle);
        header.add(labels, BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout(16, 0));
        right.setOpaque(false);
        JLabel status = new JLabel("✓ " + statusLabel(record.trangThaiPhieu()), JLabel.CENTER);
        status.setOpaque(true);
        status.setBackground(new Color(218, 250, 231));
        status.setForeground(new Color(18, 123, 73));
        status.setFont(new Font("Segoe UI", Font.BOLD, 11));
        status.setBorder(new EmptyBorder(6, 16, 6, 16));
        right.add(status, BorderLayout.CENTER);
        JButton close = new JButton("×");
        close.setForeground(Color.WHITE);
        close.setFont(new Font("Segoe UI", Font.BOLD, 20));
        close.setBorderPainted(false);
        close.setContentAreaFilled(false);
        close.setFocusPainted(false);
        close.addActionListener(event -> dispose());
        right.add(close, BorderLayout.EAST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel contentRow(JPanel left, JPanel right) {
        JPanel row = new JPanel(new GridLayout(1, 2, 10, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(left);
        row.add(right);
        return row;
    }

    private JPanel vitalsCard(String raw) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(10, 12, 12, 12)));
        JLabel heading = new JLabel("01. Dấu hiệu sinh tồn");
        heading.setForeground(MainFrame.TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        JPanel values = new JPanel(new GridLayout(1, 5, 8, 0));
        values.setOpaque(false);
        String[] labels = {"Huyết áp", "Mạch", "Nhiệt độ", "SpO₂", "Cân nặng"};
        for (String label : labels) {
            JPanel value = new JPanel(new BorderLayout(0, 3));
            value.setBackground(new Color(241, 246, 250));
            value.setBorder(new EmptyBorder(7, 9, 7, 9));
            JLabel name = new JLabel(label);
            name.setForeground(MainFrame.MUTED);
            name.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            JLabel number = new JLabel(vitalValue(raw, label));
            number.setForeground(MainFrame.TEXT);
            number.setFont(new Font("Segoe UI", Font.BOLD, 15));
            value.add(name, BorderLayout.NORTH);
            value.add(number, BorderLayout.CENTER);
            values.add(value);
        }
        card.add(heading, BorderLayout.NORTH);
        card.add(values, BorderLayout.CENTER);
        card.setAlignmentX(LEFT_ALIGNMENT);
        return card;
    }

    private String vitalValue(String raw, String label) {
        if (raw == null || raw.isBlank()) return "—";
        String regex = java.util.regex.Pattern.quote(label) + "\\s*[:=]\\s*([^,;\\n|]+)";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(regex,
                java.util.regex.Pattern.CASE_INSENSITIVE).matcher(raw);
        return matcher.find() ? matcher.group(1).trim() : "—";
    }

    private void exportPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("chi-tiet-phieu-kham-" + record.maPhieuKham() + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase().endsWith(".pdf")) {
            target = target.resolveSibling(target.getFileName() + ".pdf");
        }
        try {
            new MedicalRecordPdfService().export(record, target);
            view.component.UIStyle.showSuccess(this, "Đã xuất PDF: " + target.getFileName());
        } catch (ExportException exception) {
            view.component.UIStyle.showError(this, "Không thể xuất PDF: " + exception.getMessage());
        }
    }

    private void printRecord() {
        JTextArea preview = new JTextArea(format(record));
        preview.setFont(new Font("Monospaced", Font.PLAIN, 10));
        preview.setLineWrap(false);
        try {
            new PrintService().print(preview);
        } catch (PrinterException exception) {
            view.component.UIStyle.showError(this, "Không thể in phiếu khám: " + exception.getMessage());
        }
    }

    private JPanel infoCard(String title, String labelOne, String valueOne,
            String labelTwo, String valueTwo) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(new Color(248, 250, 252));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(11, 13, 11, 13)));
        JLabel heading = new JLabel(title);
        heading.setForeground(MainFrame.BLUE);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 10));
        JPanel values = new JPanel(new GridLayout(2, 1, 0, 3));
        values.setOpaque(false);
        values.add(valueLine(labelOne, valueOne));
        values.add(valueLine(labelTwo, valueTwo));
        card.add(heading, BorderLayout.NORTH);
        card.add(values, BorderLayout.CENTER);
        return card;
    }

    private JPanel valueLine(String label, String value) {
        JPanel line = new JPanel(new BorderLayout(8, 0));
        line.setOpaque(false);
        JLabel key = new JLabel(label);
        key.setForeground(MainFrame.MUTED);
        key.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JLabel text = new JLabel(value);
        text.setForeground(MainFrame.TEXT);
        text.setFont(new Font("Segoe UI", Font.BOLD, 11));
        line.add(key, BorderLayout.WEST);
        line.add(text, BorderLayout.CENTER);
        return line;
    }

    private JPanel contentCard(String title, String value) {
        JPanel card = new JPanel(new BorderLayout(0, 7));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(10, 12, 10, 12)));
        JLabel heading = new JLabel(title);
        heading.setForeground(MainFrame.TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        JTextArea text = new JTextArea(safe(value));
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        text.setForeground(MainFrame.TEXT);
        text.setBackground(new Color(250, 251, 253));
        text.setBorder(new EmptyBorder(8, 9, 8, 9));
        JScrollPane scroll = new JScrollPane(text);
        scroll.setBorder(null);
        scroll.setPreferredSize(new Dimension(0, 108));
        card.add(heading, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private String format(MedicalRecordDetail record) {
        return "PHÒNG KHÁM THU CÚC\n"
                + "Địa chỉ cơ sở: Chưa cấu hình\n"
                + "Điện thoại cơ sở: Chưa cấu hình\n\n"
                + "PHIẾU KHÁM\n"
                + "Mã phiếu: " + record.maPhieuKham() + "\n"
                + "Trạng thái: " + statusLabel(record.trangThaiPhieu()) + "\n"
                + "Ngày lập: " + dateTime(record.thoiGianLap()) + "\n"
                + "Ngày ký: " + dateTime(record.thoiGianKy()) + "\n\n"
                + "BỆNH NHÂN\n"
                + "Mã bệnh nhân: " + safe(record.maBenhNhan()) + "\n"
                + "Họ tên: " + safe(record.tenBenhNhan()) + "\n"
                + "Ngày sinh: " + date(record.ngaySinh()) + "\n"
                + "Giới tính: " + safe(record.gioiTinh()) + "\n"
                + "Số điện thoại: " + safe(record.soDienThoai()) + "\n"
                + "Địa chỉ: " + safe(record.diaChi()) + "\n\n"
                + "LƯỢT KHÁM\n"
                + "Mã lượt khám: " + record.maLuotKham() + "\n"
                + "Thời gian tiếp nhận: " + dateTime(record.thoiGianTiepNhan()) + "\n"
                + "Trạng thái lượt: " + statusLabel(record.trangThaiLuotKham()) + "\n\n"
                + "BÁC SĨ\n"
                + "Mã nhân viên: " + safe(record.maNhanVien()) + "\n"
                + "Họ tên: " + safe(record.tenBacSi()) + "\n"
                + "Chuyên khoa: " + safe(record.tenChuyenKhoa()) + "\n\n"
                + "NỘI DUNG KHÁM\n"
                + "Lý do khám:\n" + safe(record.lyDoKham()) + "\n\n"
                + "Triệu chứng:\n" + safe(record.trieuChung()) + "\n\n"
                + "Dấu hiệu sinh tồn:\n" + safe(record.dauHieuSinhTon()) + "\n\n"
                + "Kết quả lâm sàng:\n" + safe(record.ketQuaLamSang()) + "\n\n"
                + "Chẩn đoán:\n" + safe(record.chanDoan()) + "\n\n"
                + "Kết luận khám bệnh / hướng điều trị:\n" + safe(record.huongDieuTri()) + "\n\n"
                + "BÁC SĨ KÝ\n"
                + "Bác sĩ: " + safe(record.tenBacSi()) + "\n"
                + "Chữ ký: ____________________________";
    }

    private String dateTime(java.time.LocalDateTime value) {
        return value == null ? "—" : DATE_TIME.format(value);
    }

    private String date(java.time.LocalDate value) {
        return value == null ? "—" : DATE.format(value);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "Nhap" -> "Nháp";
            case "HoanTat" -> "Hoàn tất";
            case "DaKy" -> "Đã ký";
            case "DaKhoa" -> "Đã khóa";
            case "ChoKham" -> "Chờ khám";
            case "DangKham" -> "Đang khám";
            case "ChoKetQua" -> "Chờ kết quả";
            case "DaHuy" -> "Đã hủy";
            default -> status == null || status.isBlank() ? "—" : status;
        };
    }
}
