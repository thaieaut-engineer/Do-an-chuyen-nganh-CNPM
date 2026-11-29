package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import model.visit.VisitDetail;

final class VisitDetailDialog extends JDialog {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    VisitDetailDialog(Window owner, VisitDetail visit, boolean canViewMedicalRecord,
            Runnable onShowServiceOrders, Runnable onAdvance) {
        super(owner, "Chi tiết lượt khám " + visit.maLuotKham(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent(visit, canViewMedicalRecord, onShowServiceOrders, onAdvance));
        setMinimumSize(new Dimension(760, 540));
        setSize(860, 650);
        setLocationRelativeTo(owner);
    }

    private JPanel createContent(VisitDetail visit, boolean canViewMedicalRecord,
            Runnable onShowServiceOrders, Runnable onAdvance) {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(20, 24, 18, 24));
        JLabel title = new JLabel("Chi tiết lượt khám");
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        title.setForeground(MainFrame.TEXT);
        root.add(title, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(canViewMedicalRecord ? 3 : 3, 2, 12, 12));
        cards.setOpaque(false);
        cards.add(infoCard("LƯỢT KHÁM",
                "Mã lượt khám", Long.toString(visit.maLuotKham()),
                "Trạng thái", statusLabel(visit.trangThai()),
                "Tiếp nhận", dateTime(visit.thoiGianTiepNhan()),
                "Kết thúc", dateTime(visit.thoiGianKetThuc()),
                "Ghi chú", safe(visit.ghiChu())));
        cards.add(infoCard("BỆNH NHÂN",
                "Mã bệnh nhân", safe(visit.maBenhNhan()),
                "Họ tên", safe(visit.tenBenhNhan()),
                "Ngày sinh", date(visit.ngaySinhBenhNhan()),
                "Giới tính", safe(visit.gioiTinhBenhNhan()),
                "Điện thoại", safe(visit.soDienThoaiBenhNhan()),
                "Địa chỉ", safe(visit.diaChiBenhNhan())));
        cards.add(infoCard("BẢO HIỂM Y TẾ",
                "Số thẻ", safe(visit.soTheBHYT()),
                "Trạng thái", insuranceStatus(visit.trangThaiBHYT()),
                "Mức hưởng", insuranceRate(visit.mucHuongBHYT())));
        cards.add(infoCard("BÁC SĨ PHỤ TRÁCH",
                "Mã nhân viên", safe(visit.maNhanVien()),
                "Họ tên", safe(visit.tenBacSi()),
                "Chuyên khoa", safe(visit.tenChuyenKhoa())));
        cards.add(infoCard("LỊCH HẸN",
                "Mã lịch hẹn", visit.maLichHen() == null ? "—" : visit.maLichHen().toString(),
                "Thời gian hẹn", dateTime(visit.thoiGianHen()),
                "Trạng thái", statusLabel(visit.trangThaiLichHen())));
        if (canViewMedicalRecord) {
            cards.add(infoCard("PHIẾU KHÁM",
                    "Mã phiếu khám", visit.maPhieuKham() == null ? "Chưa có" : visit.maPhieuKham().toString(),
                    "Trạng thái", statusLabel(visit.trangThaiPhieuKham()),
                    "Chỉ định đang xử lý", Long.toString(visit.chiDinhDangXuLy())));
        }
        JScrollPane scroll = new JScrollPane(cards,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.getViewport().setOpaque(false);
        root.add(scroll, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(4, 0, 0, 0));
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        if (onShowServiceOrders != null) {
            JButton serviceOrders = new JButton("Xem chỉ định");
            view.component.UIStyle.secondaryButton(serviceOrders);
            serviceOrders.addActionListener(event -> {
                dispose();
                onShowServiceOrders.run();
            });
            actions.add(serviceOrders);
        }
        if (onAdvance != null) {
            JButton advance = new JButton(nextStatusLabel(visit.trangThai()));
            view.component.UIStyle.primaryButton(advance);
            advance.addActionListener(event -> {
                dispose();
                onAdvance.run();
            });
            actions.add(advance);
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

    private JPanel infoCard(String title, String... values) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(11, 13, 11, 13)));
        JLabel heading = new JLabel(title);
        heading.setForeground(MainFrame.BLUE);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 10));
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        for (int i = 0; i + 1 < values.length; i += 2) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(2, 0, 2, 0));
            JLabel label = new JLabel(values[i]);
            label.setForeground(MainFrame.MUTED);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            JLabel value = new JLabel(values[i + 1]);
            value.setForeground(MainFrame.TEXT);
            value.setFont(new Font("Segoe UI", Font.BOLD, 11));
            if ("Trạng thái".equals(values[i])) {
                value.setForeground(new Color(28, 125, 117));
            }
            row.add(label, BorderLayout.WEST);
            row.add(value, BorderLayout.CENTER);
            content.add(row);
        }
        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private String format(VisitDetail visit, boolean canViewMedicalRecord) {
        String details = "LƯỢT KHÁM\n"
                + "Mã lượt khám: " + visit.maLuotKham() + "\n"
                + "Trạng thái: " + statusLabel(visit.trangThai()) + "\n"
                + "Tiếp nhận: " + dateTime(visit.thoiGianTiepNhan()) + "\n"
                + "Kết thúc: " + dateTime(visit.thoiGianKetThuc()) + "\n"
                + "Ghi chú: " + safe(visit.ghiChu()) + "\n\n"
                + "BỆNH NHÂN\n"
                + "Mã bệnh nhân: " + safe(visit.maBenhNhan()) + "\n"
                + "Họ tên: " + safe(visit.tenBenhNhan()) + "\n"
                + "Ngày sinh: " + date(visit.ngaySinhBenhNhan()) + "\n"
                + "Giới tính: " + safe(visit.gioiTinhBenhNhan()) + "\n"
                + "Số điện thoại: " + safe(visit.soDienThoaiBenhNhan()) + "\n"
                + "Địa chỉ: " + safe(visit.diaChiBenhNhan()) + "\n\n"
                + "BẢO HIỂM Y TẾ\n"
                + "Số thẻ: " + safe(visit.soTheBHYT()) + "\n"
                + "Trạng thái: " + insuranceStatus(visit.trangThaiBHYT()) + "\n"
                + "Mức hưởng: " + insuranceRate(visit.mucHuongBHYT()) + "\n\n"
                + "BÁC SĨ PHỤ TRÁCH\n"
                + "Mã nhân viên: " + safe(visit.maNhanVien()) + "\n"
                + "Họ tên: " + safe(visit.tenBacSi()) + "\n"
                + "Chuyên khoa: " + safe(visit.tenChuyenKhoa()) + "\n\n"
                + "LỊCH HẸN\n"
                + "Mã lịch hẹn: " + (visit.maLichHen() == null ? "—" : visit.maLichHen()) + "\n"
                + "Thời gian hẹn: " + dateTime(visit.thoiGianHen()) + "\n"
                + "Trạng thái lịch hẹn: " + statusLabel(visit.trangThaiLichHen());
        if (canViewMedicalRecord) {
            details += "\n\nPHIẾU KHÁM\n"
                    + "Mã phiếu khám: "
                    + (visit.maPhieuKham() == null ? "Chưa có" : visit.maPhieuKham()) + "\n"
                    + "Trạng thái phiếu: " + statusLabel(visit.trangThaiPhieuKham()) + "\n"
                    + "Chỉ định dịch vụ đang xử lý: " + visit.chiDinhDangXuLy();
        }
        return details;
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

    private String insuranceStatus(String status) {
        return switch (status == null ? "" : status) {
            case "HopLe" -> "Hợp lệ";
            case "HetHan" -> "Hết hạn";
            case "ChoXacMinh" -> "Chờ xác minh";
            case "KhongHopLe" -> "Không hợp lệ";
            default -> status == null || status.isBlank() ? "Chưa đăng ký" : status;
        };
    }

    private String insuranceRate(java.math.BigDecimal rate) {
        return rate == null ? "—" : rate.stripTrailingZeros().toPlainString() + "%";
    }

    private String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "ChoKham" -> "Chờ khám";
            case "DangKham" -> "Đang khám";
            case "ChoKetQua" -> "Chờ kết quả";
            case "HoanTat" -> "Hoàn tất";
            case "DaHuy" -> "Đã hủy";
            case "DaDen" -> "Đã đến";
            case "ChoXacNhan" -> "Chờ xác nhận";
            case "DaXacNhan" -> "Đã xác nhận";
            case "VangMat" -> "Vắng mặt";
            case "Nhap" -> "Nháp";
            case "DaKy" -> "Đã ký";
            case "DaKhoa" -> "Đã khóa";
            default -> status == null || status.isBlank() ? "—" : status;
        };
    }

    private String nextStatusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "ChoKham" -> "Bắt đầu khám";
            case "DangKham" -> "Chuyển chờ kết quả";
            case "ChoKetQua" -> "Hoàn thành lượt khám";
            default -> "Chuyển trạng thái";
        };
    }
}
