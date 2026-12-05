package view;

import bus.appointment.AppointmentException;
import bus.appointment.LichHenBUS;
import bus.patient.BenhNhanBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.appointment.AppointmentHistoryEntry;
import model.appointment.LichHen;
import model.auth.AuthenticatedSession;
import model.report.ReportDocument;
import service.export.ExportException;
import service.export.ExportPermissionService;
import service.export.AppointmentSlipPdfService;
import service.export.PdfExportService;
import view.component.UIStyle;

final class AppointmentDetailDialog extends JDialog {
    private static final Logger LOGGER =
            Logger.getLogger(AppointmentDetailDialog.class.getName());
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final AuthenticatedSession session;
    private final LichHenBUS appointmentBUS;
    private final BenhNhanBUS patientBUS;
    private final long appointmentId;
    private final JPanel details = new JPanel(new java.awt.GridLayout(0, 4, 18, 8));
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Thời điểm", "Người thay đổi", "Hành động",
                "Lý do", "Giá trị mới"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel message = new JLabel("Đang tải chi tiết lịch hẹn...");
    private JButton editButton;
    private JButton confirmButton;
    private JButton cancelButton;
    private JButton noShowButton;
    private JButton exportPdfButton;
    private LichHen loadedAppointment;

    AppointmentDetailDialog(
            Frame owner, AuthenticatedSession session,
            LichHenBUS appointmentBUS, BenhNhanBUS patientBUS, long appointmentId) {
        super(owner, "Chi tiết lịch hẹn", true);
        this.session = session;
        this.appointmentBUS = appointmentBUS;
        this.patientBUS = patientBUS;
        this.appointmentId = appointmentId;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        setMinimumSize(new Dimension(760, 560));
        setSize(860, 650);
        setLocationRelativeTo(null);
        loadData();
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(20, 24, 18, 24));
        details.setOpaque(false);
        details.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(14, 16, 14, 16)));
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        JLabel title = new JLabel("Thông tin lịch hẹn");
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(MainFrame.TEXT);
        message.setForeground(MainFrame.MUTED);
        message.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        top.add(title, BorderLayout.NORTH);
        top.add(message, BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);
        JTable history = new JTable(historyModel);
        view.component.UIStyle.table(history);
        history.setRowHeight(32);
        history.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        history.setFillsViewportHeight(true);
        history.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        history.setPreferredScrollableViewportSize(new Dimension(760, 165));
        history.getColumnModel().getColumn(0).setPreferredWidth(145);
        history.getColumnModel().getColumn(1).setPreferredWidth(130);
        history.getColumnModel().getColumn(2).setPreferredWidth(125);
        history.getColumnModel().getColumn(3).setPreferredWidth(175);
        JScrollPane historyScroll = new JScrollPane(history);
        historyScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                "Lịch sử thay đổi"));
        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(details, BorderLayout.NORTH);
        center.add(historyScroll, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        editButton = new JButton("Chỉnh sửa");
        confirmButton = new JButton("Xác nhận");
        cancelButton = new JButton("Hủy lịch");
        noShowButton = new JButton("Đánh dấu vắng");
        exportPdfButton = new JButton("PDF");
        JButton close = new JButton("Đóng");
        view.component.UIStyle.secondaryButton(editButton);
        view.component.UIStyle.primaryButton(confirmButton);
        view.component.UIStyle.dangerButton(cancelButton);
        view.component.UIStyle.secondaryButton(noShowButton);
        view.component.UIStyle.dangerButton(exportPdfButton);
        view.component.UIStyle.secondaryButton(close);
        editButton.setVisible(false);
        confirmButton.setVisible(false);
        cancelButton.setVisible(false);
        noShowButton.setVisible(false);
        exportPdfButton.setVisible(false);
        editButton.addActionListener(event -> {
            dispose();
            new AppointmentDialog((Frame) getOwner(), session, appointmentBUS, patientBUS, appointmentId, ignored -> { }).setVisible(true);
        });
        confirmButton.addActionListener(event -> runAction("confirm"));
        cancelButton.addActionListener(event -> runAction("cancel"));
        noShowButton.addActionListener(event -> runAction("noShow"));
        exportPdfButton.addActionListener(event -> exportPdf());
        close.addActionListener(event -> dispose());
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 7, 0));
        buttons.setOpaque(false);
        buttons.add(editButton); buttons.add(confirmButton); buttons.add(cancelButton); buttons.add(noShowButton);
        buttons.add(exportPdfButton);
        buttons.add(close);
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private void loadData() {
        new SwingWorker<DetailData, Void>() {
            @Override
            protected DetailData doInBackground() throws AppointmentException {
                LichHen appointment = appointmentBUS.getById(session, appointmentId);
                List<AppointmentHistoryEntry> history =
                        appointmentBUS.getHistory(session, appointmentId);
                return new DetailData(appointment, history);
            }

            @Override
            protected void done() {
                try {
                    DetailData data = get();
                    populateDetails(data.appointment());
                    populateHistory(data.history());
                    message.setText(" ");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showFailure("Tải chi tiết lịch hẹn bị gián đoạn.", exception);
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    showFailure(cause instanceof AppointmentException
                            ? cause.getMessage() : "Không thể tải chi tiết lịch hẹn.", cause);
                }
            }
        }.execute();
    }

    private void populateDetails(LichHen appointment) {
        loadedAppointment = appointment;
        boolean canManage = canManageAppointment(appointment.maNhanVien());
        boolean waiting = "ChoXacNhan".equals(appointment.trangThai());
        boolean confirmed = "DaXacNhan".equals(appointment.trangThai());
        boolean canCancelOwn = canCancelOwnAppointment(appointment.maNhanVien());
        boolean canStatusOwn = canStatusOwnAppointment(appointment.maNhanVien());
        editButton.setVisible(canManage && (waiting || confirmed));
        confirmButton.setVisible((canManage || canStatusOwn) && waiting);
        cancelButton.setVisible((canManage || canCancelOwn) && (waiting || confirmed));
        noShowButton.setVisible((canManage || canStatusOwn) && confirmed);
        exportPdfButton.setVisible(session.hasPermission("LH_QUANLY")
                || session.hasPermission("LH_HUY_CUA_MINH"));
        addValue("Mã lịch hẹn", Long.toString(appointment.maLichHen()));
        addValue("Trạng thái", statusLabel(appointment.trangThai()));
        addValue("Ngày giờ", appointment.thoiGianHen() == null
                ? "—" : appointment.thoiGianHen().format(DATE_TIME));
        addValue("Mã bệnh nhân", appointment.maBenhNhan());
        addValue("Bệnh nhân", appointment.tenBenhNhan());
        addValue("Điện thoại", empty(appointment.soDienThoaiBenhNhan()));
        addValue("Bác sĩ", empty(appointment.tenBacSi()));
        addValue("Chuyên khoa", empty(appointment.tenChuyenKhoa()));
        addValue("Mã khung giờ", appointment.maKhungGio() == null
                ? "—" : appointment.maKhungGio().toString());
        addValue("Người tạo lịch", empty(appointment.tenNguoiTao()));
        addValue("Lý do khám", empty(appointment.lyDoKham()));
        addValue("Ghi chú", empty(appointment.ghiChu()));
    }

    private void addValue(String labelText, String valueText) {
        JLabel label = new JLabel(labelText);
        label.setForeground(MainFrame.MUTED);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        JLabel value = new JLabel(empty(valueText));
        value.setForeground(MainFrame.TEXT);
        value.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        if ("Trạng thái".equals(labelText)) {
            value.setOpaque(true);
            value.setForeground(Color.WHITE);
            value.setBackground(new Color(38, 157, 105));
            value.setBorder(new EmptyBorder(4, 8, 4, 8));
        }
        details.add(label);
        details.add(value);
    }

    private void populateHistory(List<AppointmentHistoryEntry> entries) {
        historyModel.setRowCount(0);
        for (AppointmentHistoryEntry entry : entries) {
            historyModel.addRow(new Object[]{
                entry.thoiDiem() == null ? "—" : entry.thoiDiem().format(DATE_TIME),
                empty(entry.nguoiThayDoi()),
                entry.hanhDong(),
                empty(entry.lyDo()),
                empty(entry.giaTriMoi())
            });
        }
        if (entries.isEmpty()) {
            historyModel.addRow(new Object[]{"—", "—", "Chưa có lịch sử", "—", "—"});
        }
    }

    private void showFailure(String error, Throwable cause) {
        message.setForeground(new Color(190, 62, 62));
        message.setText(error);
        if (!(cause instanceof AppointmentException)) {
            LOGGER.log(Level.SEVERE, "Unexpected appointment detail error.", cause);
        }
    }

    private void runAction(String action) {
        try {
            if ("confirm".equals(action)) {
                appointmentBUS.confirm(session, appointmentId);
            } else {
                String reason = JOptionPane.showInputDialog(this, "Lý do thao tác:", "Cập nhật lịch hẹn", JOptionPane.PLAIN_MESSAGE);
                if (reason == null) return;
                if (reason.isBlank()) reason = "Cập nhật từ cửa sổ chi tiết";
                if ("cancel".equals(action)) appointmentBUS.cancel(session, appointmentId, reason.trim());
                else appointmentBUS.markNoShow(session, appointmentId, reason.trim());
            }
            message.setForeground(MainFrame.MUTED);
            message.setText("Đã cập nhật lịch hẹn.");
            loadData();
        } catch (AppointmentException | RuntimeException exception) {
            showFailure(exception.getMessage(), exception);
        }
    }

    private void exportPdf() {
        try {
            new ExportPermissionService().require(session, "LH_QUANLY");
            if (loadedAppointment == null) {
                return;
            }
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File(
                    "chi-tiet-lich-hen-" + loadedAppointment.maLichHen() + ".pdf"));
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            Path target = chooser.getSelectedFile().toPath();
            if (!target.getFileName().toString().toLowerCase().endsWith(".pdf")) {
                target = target.resolveSibling(target.getFileName() + ".pdf");
            }
            List<List<Object>> rows = new ArrayList<>();
            addRow(rows, "Mã lịch hẹn", loadedAppointment.maLichHen());
            addRow(rows, "Trạng thái", statusLabel(loadedAppointment.trangThai()));
            addRow(rows, "Ngày giờ", loadedAppointment.thoiGianHen());
            addRow(rows, "Mã bệnh nhân", empty(loadedAppointment.maBenhNhan()));
            addRow(rows, "Bệnh nhân", empty(loadedAppointment.tenBenhNhan()));
            addRow(rows, "Điện thoại", empty(loadedAppointment.soDienThoaiBenhNhan()));
            addRow(rows, "Bác sĩ", empty(loadedAppointment.tenBacSi()));
            addRow(rows, "Chuyên khoa", empty(loadedAppointment.tenChuyenKhoa()));
            addRow(rows, "Lý do khám", empty(loadedAppointment.lyDoKham()));
            addRow(rows, "Ghi chú", empty(loadedAppointment.ghiChu()));
            ReportDocument report = new ReportDocument(
                    "Chi tiết lịch hẹn #" + loadedAppointment.maLichHen(),
                    "chi-tiet-lich-hen-" + loadedAppointment.maLichHen(),
                    session.getEmployeeName(),
                    java.time.LocalDateTime.now(),
                    List.of("Thông tin", "Giá trị"), rows);
            new AppointmentSlipPdfService().export(loadedAppointment, target);
            UIStyle.showSuccess(this, "Đã xuất thành công: " + target.getFileName());
        } catch (SecurityException | ExportException exception) {
            UIStyle.showError(this, "Không thể xuất PDF: " + exception.getMessage());
        }
    }

    private void addRow(List<List<Object>> rows, String label, Object value) {
        List<Object> row = new ArrayList<>();
        row.add(label);
        row.add(value);
        rows.add(row);
    }

    private boolean canManageAppointment(String doctorId) {
        if (!session.hasPermission("LH_QUANLY")) {
            return false;
        }
        return !session.hasRole("VT-BACSI")
                || session.getEmployeeId().equals(doctorId);
    }

    private boolean canCancelOwnAppointment(String doctorId) {
        return session.hasPermission("LH_HUY_CUA_MINH")
                && session.hasRole("VT-BACSI")
                && session.getEmployeeId() != null
                && session.getEmployeeId().equals(doctorId);
    }

    private boolean canStatusOwnAppointment(String doctorId) {
        return session.hasPermission("LH_XULY_CUA_MINH")
                && session.hasRole("VT-BACSI")
                && session.getEmployeeId() != null
                && session.getEmployeeId().equals(doctorId);
    }

    private String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "ChoXacNhan" -> "Chờ xác nhận";
            case "DaXacNhan" -> "Đã xác nhận";
            case "DaDen" -> "Đã đến";
            case "DangKham" -> "Đang khám";
            case "HoanTat" -> "Hoàn tất";
            case "DaHuy" -> "Đã hủy";
            case "VangMat" -> "Vắng mặt";
            default -> empty(status);
        };
    }

    private String empty(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private record DetailData(LichHen appointment, List<AppointmentHistoryEntry> history) {
    }
}
