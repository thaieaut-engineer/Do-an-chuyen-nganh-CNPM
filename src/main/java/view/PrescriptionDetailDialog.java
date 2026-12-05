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
import javax.swing.JFileChooser;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.border.EmptyBorder;
import model.prescription.PrescriptionDetail;
import model.prescription.PrescriptionLineDetail;
import service.export.ExportException;
import service.export.PrintService;
import service.export.PrescriptionPdfService;

final class PrescriptionDetailDialog extends JDialog {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color CARD_BACKGROUND = new Color(0xFBFCFD);
    private static final Color CARD_HEADER = new Color(0xF2F6F8);
    private final PrescriptionDetail detail;
    private final boolean canExport;

    PrescriptionDetailDialog(Window owner, PrescriptionDetail detail,
            Runnable onEdit, Runnable onCancel, Runnable onSign, boolean canExport) {
        super(owner, "Chi tiết đơn thuốc " + detail.maDonThuoc(), ModalityType.APPLICATION_MODAL);
        this.detail = detail;
        this.canExport = canExport;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent(detail, onEdit, onCancel, onSign));
        setMinimumSize(new Dimension(760, 520));
        setSize(900, 620);
        setLocationRelativeTo(null);
    }

    private JPanel createContent(PrescriptionDetail detail,
            Runnable onEdit, Runnable onCancel, Runnable onSign) {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(18, 22, 16, 22));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Chi tiết đơn thuốc");
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        title.setForeground(MainFrame.TEXT);
        JLabel subtitle = new JLabel("Thông tin kê đơn, bệnh nhân và danh sách thuốc");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(MainFrame.MUTED);
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);
        header.add(heading, BorderLayout.WEST);
        header.add(statusBadge(detail.trangThai()), BorderLayout.EAST);
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        JPanel summary = new JPanel(new GridLayout(0, 2, 12, 12));
        summary.setOpaque(false);
        summary.add(section("Thông tin đơn thuốc", new String[][]{
            {"Mã đơn thuốc", Long.toString(detail.maDonThuoc())},
            {"Ngày kê", dateTime(detail.ngayKe())},
            {"Trạng thái", statusLabel(detail.trangThai())},
            {"Tình trạng xuất", detail.daXuatThuoc()
                    ? "Đã liên kết phiếu xuất" : "Chưa xuất thuốc"}
        }));
        summary.add(section("Lượt khám", new String[][]{
            {"Mã lượt khám", Long.toString(detail.maLuotKham())},
            {"Tiếp nhận", dateTime(detail.thoiGianTiepNhan())},
            {"Trạng thái lượt khám", statusLabel(detail.trangThaiLuotKham())},
            {"Chuyên khoa", safe(detail.tenChuyenKhoa())}
        }));
        summary.add(section("Bệnh nhân", new String[][]{
            {"Họ tên", safe(detail.tenBenhNhan())},
            {"Mã bệnh nhân", safe(detail.maBenhNhan())},
            {"Ngày sinh", date(detail.ngaySinh())},
            {"Giới tính", safe(detail.gioiTinh())},
            {"Điện thoại", safe(detail.soDienThoai())}
        }));
        summary.add(section("Bác sĩ kê đơn", new String[][]{
            {"Họ tên", safe(detail.tenBacSi())},
            {"Mã nhân viên", safe(detail.maBacSi())}
        }));
        body.add(summary, BorderLayout.NORTH);

        JPanel prescription = new JPanel(new BorderLayout(0, 8));
        prescription.setOpaque(false);
        JLabel tableTitle = new JLabel("Danh sách thuốc (" + detail.lines().size() + " dòng)");
        tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tableTitle.setForeground(MainFrame.TEXT);
        prescription.add(tableTitle, BorderLayout.NORTH);
        prescription.add(createMedicineTable(detail), BorderLayout.CENTER);
        body.add(prescription, BorderLayout.CENTER);

        JPanel note = new JPanel(new BorderLayout(8, 0));
        note.setBackground(new Color(0xF5F8FA));
        note.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(8, 10, 8, 10)));
        JLabel noteTitle = new JLabel("Lời dặn");
        noteTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        noteTitle.setForeground(MainFrame.TEXT);
        note.add(noteTitle, BorderLayout.WEST);
        JLabel noteText = new JLabel(safe(detail.loiDan()));
        noteText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        noteText.setForeground(MainFrame.TEXT);
        note.add(noteText, BorderLayout.CENTER);
        body.add(note, BorderLayout.SOUTH);

        JPanel scrollContent = new JPanel(new BorderLayout(0, 12));
        scrollContent.setBackground(Color.WHITE);
        scrollContent.add(header, BorderLayout.NORTH);
        scrollContent.add(body, BorderLayout.CENTER);
        JScrollPane contentScroll = new JScrollPane(scrollContent);
        contentScroll.setBorder(BorderFactory.createEmptyBorder());
        contentScroll.getViewport().setBackground(Color.WHITE);
        contentScroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(contentScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, MainFrame.BORDER));
        JLabel hint = new JLabel(detail.daXuatThuoc()
                ? "Đơn thuốc đã được liên kết với nghiệp vụ xuất thuốc."
                : "Kê đơn thuốc không làm thay đổi tồn kho.");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        hint.setForeground(MainFrame.MUTED);
        footer.add(hint, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        actions.setOpaque(false);
        if (canExport) {
            JButton pdf = new JButton("PDF");
            view.component.UIStyle.dangerButton(pdf);
            pdf.addActionListener(event -> exportPdf());
            actions.add(pdf);
            JButton print = new JButton("In");
            view.component.UIStyle.lightInfoButton(print);
            print.addActionListener(event -> printPrescription());
            actions.add(print);
        }
        if (onEdit != null) {
            JButton edit = new JButton("Chỉnh sửa");
            view.component.UIStyle.primaryButton(edit);
            edit.addActionListener(event -> { dispose(); onEdit.run(); });
            actions.add(edit);
        }
        if (onCancel != null) {
            JButton cancel = new JButton("Hủy đơn");
            view.component.UIStyle.dangerButton(cancel);
            cancel.addActionListener(event -> { dispose(); onCancel.run(); });
            actions.add(cancel);
        }
        if (onSign != null) {
            JButton sign = new JButton("Ký đơn");
            view.component.UIStyle.primaryButton(sign);
            sign.addActionListener(event -> {
                if (javax.swing.JOptionPane.showConfirmDialog(
                        this, "Xác nhận ký đơn thuốc? Sau khi ký sẽ không thể chỉnh sửa.",
                        "Ký đơn thuốc", javax.swing.JOptionPane.YES_NO_OPTION)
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
        actions.add(close);
        footer.add(actions, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private void exportPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("don-thuoc-" + detail.maDonThuoc() + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase().endsWith(".pdf")) {
            target = target.resolveSibling(target.getFileName() + ".pdf");
        }
        try {
            new PrescriptionPdfService().export(detail, target);
            view.component.UIStyle.showSuccess(this, "Đã xuất PDF: " + target.getFileName());
        } catch (ExportException exception) {
            view.component.UIStyle.showError(this, "Không thể xuất PDF: " + exception.getMessage());
        }
    }

    private void printPrescription() {
        JTextArea preview = new JTextArea(documentText(detail));
        preview.setFont(new Font("Monospaced", Font.PLAIN, 10));
        preview.setLineWrap(false);
        try {
            new PrintService().print(preview);
        } catch (PrinterException exception) {
            view.component.UIStyle.showError(this, "Không thể in đơn thuốc: "
                    + exception.getMessage());
        }
    }

    private JScrollPane createMedicineTable(PrescriptionDetail detail) {
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Mã thuốc", "Tên thuốc", "Hoạt chất / hàm lượng",
                    "Liều dùng", "Đường dùng", "Tần suất", "Thời gian",
                    "Số lượng", "Đơn vị", "Hướng dẫn"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (PrescriptionLineDetail line : detail.lines()) {
            model.addRow(new Object[]{
                line.maThuoc(), line.tenThuoc(), join(line.hoatChat(), line.hamLuong()),
                line.lieuDung(), safe(line.duongDung()), safe(line.tanSuat()),
                safe(line.thoiGianDung()), line.soLuong(), safe(line.donViTinh()),
                safe(line.huongDan())
            });
        }
        JTable table = new JTable(model);
        view.component.UIStyle.table(table);
        table.setRowHeight(40);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        JTableHeader tableHeader = table.getTableHeader();
        tableHeader.setPreferredSize(new Dimension(0, 40));
        tableHeader.setReorderingAllowed(false);
        int[] widths = {105, 170, 190, 125, 105, 170, 105, 90, 85, 260};
        for (int index = 0; index < widths.length; index++) {
            table.getColumnModel().getColumn(index).setPreferredWidth(widths[index]);
        }
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        return scroll;
    }

    private String documentText(PrescriptionDetail detail) {
        StringBuilder text = new StringBuilder();
        text.append("ĐƠN THUỐC\n").append("=".repeat(72)).append('\n');
        text.append("Mã đơn thuốc: ").append(detail.maDonThuoc()).append('\n');
        text.append("Ngày kê: ").append(dateTime(detail.ngayKe())).append('\n');
        text.append("Bệnh nhân: ").append(safe(detail.tenBenhNhan())).append(" (")
                .append(safe(detail.maBenhNhan())).append(")\n");
        text.append("Bác sĩ kê đơn: ").append(safe(detail.tenBacSi())).append("\n\n");
        text.append("DANH SÁCH THUỐC\n");
        for (PrescriptionLineDetail line : detail.lines()) {
            text.append("- ").append(line.tenThuoc())
                    .append(" | ").append(join(line.hoatChat(), line.hamLuong()))
                    .append(" | SL: ").append(line.soLuong())
                    .append(" | Đường dùng: ").append(safe(line.duongDung()))
                    .append(" | Liều dùng: ").append(safe(line.lieuDung()))
                    .append(" | Tần suất: ").append(safe(line.tanSuat())).append('\n');
        }
        text.append("\nLời dặn: ").append(safe(detail.loiDan())).append('\n');
        return text.toString();
    }

    private JPanel section(String titleText, String[][] values) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BACKGROUND);
        card.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setForeground(MainFrame.TEXT);
        title.setOpaque(true);
        title.setBackground(CARD_HEADER);
        title.setBorder(new EmptyBorder(9, 12, 8, 12));
        card.add(title, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(9, 12, 10, 12));
        for (int index = 0; index < values.length; index++) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = index;
            labelConstraints.anchor = GridBagConstraints.NORTHWEST;
            labelConstraints.insets = new Insets(0, 0, 6, 12);
            JLabel label = new JLabel(values[index][0]);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            label.setForeground(MainFrame.MUTED);
            content.add(label, labelConstraints);

            GridBagConstraints valueConstraints = new GridBagConstraints();
            valueConstraints.gridx = 1;
            valueConstraints.gridy = index;
            valueConstraints.weightx = 1;
            valueConstraints.fill = GridBagConstraints.HORIZONTAL;
            valueConstraints.anchor = GridBagConstraints.NORTHWEST;
            valueConstraints.insets = new Insets(0, 0, 6, 0);
            JLabel value = new JLabel(values[index][1]);
            value.setFont(new Font("Segoe UI", Font.BOLD, 12));
            value.setForeground(MainFrame.TEXT);
            value.setHorizontalAlignment(SwingConstants.LEFT);
            content.add(value, valueConstraints);
        }
        card.add(content, BorderLayout.CENTER);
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
            case "DaCapPhat", "DaGuiKho", "DaKy" -> new Color(0x2E8B68);
            case "Huy" -> new Color(0xC44D5A);
            case "DangKham", "ChoKetQua" -> new Color(0x3C79B8);
            default -> new Color(0xB4771A);
        };
    }

    private String join(String first, String second) {
        if (first == null || first.isBlank()) return safe(second);
        if (second == null || second.isBlank()) return first;
        return first + " · " + second;
    }

    private String date(LocalDate value) {
        return value == null ? "—" : DATE.format(value);
    }

    private String dateTime(java.time.LocalDateTime value) {
        return value == null ? "—" : DATE_TIME.format(value);
    }

    private String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "Nhap" -> "Nháp";
            case "DaKy" -> "Đã ký";
            case "DaGuiKho" -> "Đã gửi kho";
            case "DaCapPhat" -> "Đã cấp phát";
            case "Huy" -> "Đã hủy";
            case "DangKham" -> "Đang khám";
            case "ChoKetQua" -> "Chờ kết quả";
            case "HoanTat" -> "Hoàn tất";
            default -> safe(status);
        };
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }
}
