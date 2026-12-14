package view;

import bus.reception.TiepNhanBUS;
import bus.reception.TiepNhanException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import model.auth.AuthenticatedSession;
import model.reception.ReceptionAppointment;
import view.component.UIStyle;

final class ReceptionDialog extends JDialog {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AuthenticatedSession session;
    private final TiepNhanBUS receptionBUS;
    private final long appointmentId;
    private final JLabel message = new JLabel(" ");
    private final JButton confirmButton = new JButton("Xác nhận tiếp nhận");
    private final JButton cancelButton = new JButton("Hủy");
    private final JPanel patientCard = new JPanel(new BorderLayout());
    private final JPanel appointmentCard = new JPanel(new BorderLayout());
    private final JTextArea noteArea = new JTextArea(3, 30);
    private boolean busy;
    private boolean detailsLoaded;

    ReceptionDialog(Frame owner, AuthenticatedSession session, TiepNhanBUS receptionBUS, long appointmentId) {
        super(owner, "Tiếp nhận bệnh nhân", true);
        this.session = session;
        this.receptionBUS = receptionBUS;
        this.appointmentId = appointmentId;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        setMinimumSize(new Dimension(600, 480));
        Dimension available = java.awt.GraphicsEnvironment
                .getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize();
        setSize(Math.min(760, available.width - 40), Math.min(620, available.height - 40));
        setLocationRelativeTo(owner);
        reloadDetails();
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UIStyle.PAGE);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.NAVY);
        header.setBorder(new EmptyBorder(16, 20, 14, 20));
        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new javax.swing.BoxLayout(title, javax.swing.BoxLayout.Y_AXIS));
        JLabel heading = new JLabel("Tiếp nhận bệnh nhân");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Xác nhận bệnh nhân đã đến và tạo lượt khám");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(205, 218, 232));
        title.add(heading);
        title.add(javax.swing.Box.createVerticalStrut(4));
        title.add(subtitle);
        header.add(title, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(UIStyle.PAGE);
        content.setBorder(new EmptyBorder(16, 18, 12, 18));
        JPanel cards = new JPanel(new GridBagLayout());
        cards.setOpaque(false);
        GridBagConstraints cardConstraints = new GridBagConstraints();
        cardConstraints.gridy = 0;
        cardConstraints.weightx = 1;
        cardConstraints.fill = GridBagConstraints.BOTH;
        cardConstraints.insets = new Insets(0, 0, 0, 8);
        cards.add(patientCard, cardConstraints);
        cardConstraints.gridx = 1;
        cardConstraints.insets = new Insets(0, 0, 0, 0);
        cards.add(appointmentCard, cardConstraints);
        content.add(cards, BorderLayout.NORTH);

        JPanel notePanel = new JPanel(new BorderLayout(0, 6));
        notePanel.setOpaque(false);
        JLabel noteLabel = sectionTitle("Ghi chú tiếp nhận");
        notePanel.add(noteLabel, BorderLayout.NORTH);
        UIStyle.textArea(noteArea);
        noteArea.setRows(4);
        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        JScrollPane noteScroll = new JScrollPane(noteArea);
        noteScroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        noteScroll.setPreferredSize(new Dimension(0, 96));
        noteScroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        notePanel.add(noteScroll, BorderLayout.CENTER);
        content.add(notePanel, BorderLayout.CENTER);

        JScrollPane contentScroll = new JScrollPane(content);
        contentScroll.setBorder(null);
        contentScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        contentScroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        contentScroll.getViewport().setBackground(UIStyle.PAGE);

        message.setForeground(new Color(190, 62, 62));
        message.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        footer.add(message, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        cancelButton.addActionListener(event -> dispose());
        UIStyle.secondaryButton(cancelButton);
        UIStyle.primaryButton(confirmButton);
        UIStyle.compactButton(cancelButton);
        UIStyle.compactButton(confirmButton);
        confirmButton.addActionListener(event -> confirmReception());
        buttons.add(cancelButton);
        buttons.add(confirmButton);
        footer.add(buttons, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);
        root.add(contentScroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        populateCard(patientCard, "01. Thông tin bệnh nhân", new String[][]{
            {"Trạng thái", "Đang tải..."}
        }, false);
        populateCard(appointmentCard, "02. Thông tin lịch hẹn", new String[][]{
            {"Trạng thái", "Đang tải..."}
        }, false);
        return root;
    }

    private void reloadDetails() {
        detailsLoaded = false;
        setBusy(true, "Đang tải thông tin tiếp nhận...");
        new SwingWorker<ReceptionAppointment, Void>() {
            @Override
            protected ReceptionAppointment doInBackground() throws TiepNhanException {
                return receptionBUS.getAppointment(session, appointmentId);
            }

            @Override
            protected void done() {
                try {
                    ReceptionAppointment appointment = get();
                    populateCard(patientCard, "01. Thông tin bệnh nhân", new String[][]{
                        {"Mã bệnh nhân", safe(appointment.maBenhNhan())},
                        {"Họ tên", safe(appointment.hoTenBenhNhan())},
                        {"Ngày sinh", "Chưa cập nhật"},
                        {"Giới tính", "Chưa cập nhật"},
                        {"Số điện thoại", safe(appointment.soDienThoaiBenhNhan())},
                        {"Địa chỉ", "Chưa cập nhật"},
                        {"Email", "Chưa cập nhật"}
                    }, false);
                    populateCard(appointmentCard, "02. Thông tin lịch hẹn", new String[][]{
                        {"Mã lịch hẹn", String.valueOf(appointment.maLichHen())},
                        {"Thời gian hẹn", formatTime(appointment.thoiGianHen())},
                        {"Bác sĩ", safe(appointment.tenBacSi())},
                        {"Chuyên khoa", safe(appointment.tenChuyenKhoa())},
                        {"Lý do khám", safe(appointment.lyDoKham())},
                        {"Trạng thái", statusLabel(appointment.trangThai())}
                    }, true);
                    detailsLoaded = true;
                    setBusy(false, "Sẵn sàng tiếp nhận bệnh nhân.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    setBusy(false, "Tải chi tiết lịch hẹn bị gián đoạn.");
                } catch (ExecutionException exception) {
                    setBusy(false, exception.getCause() instanceof TiepNhanException
                            ? exception.getCause().getMessage() : "Không thể tải chi tiết lịch hẹn.");
                }
            }
        }.execute();
    }

    private JLabel sectionTitle(String text) {
        JLabel title = new JLabel(text);
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setForeground(UIStyle.PRIMARY_DARK);
        return title;
    }

    private void populateCard(JPanel card, String title, String[][] values, boolean statusBadge) {
        card.removeAll();
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(12, 14, 10, 14)));
        card.add(sectionTitle(title), BorderLayout.NORTH);

        JPanel rows = new JPanel(new GridBagLayout());
        rows.setOpaque(false);
        for (int i = 0; i < values.length; i++) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = i;
            labelConstraints.anchor = GridBagConstraints.NORTHWEST;
            labelConstraints.insets = new Insets(6, 0, 0, 10);
            JLabel label = new JLabel(values[i][0]);
            label.setForeground(MainFrame.MUTED);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            rows.add(label, labelConstraints);

            GridBagConstraints valueConstraints = new GridBagConstraints();
            valueConstraints.gridx = 1;
            valueConstraints.gridy = i;
            valueConstraints.weightx = 1;
            valueConstraints.fill = GridBagConstraints.HORIZONTAL;
            valueConstraints.anchor = GridBagConstraints.NORTHWEST;
            valueConstraints.insets = new Insets(6, 0, 0, 0);
            JLabel value = new JLabel(safe(values[i][1]));
            value.setFont(new Font("Segoe UI", Font.BOLD, 12));
            value.setForeground(MainFrame.TEXT);
            if (statusBadge && "Trạng thái".equals(values[i][0])) {
                value.setOpaque(true);
                value.setForeground(UIStyle.SUCCESS);
                value.setBackground(new Color(0xE4F6EE));
                value.setBorder(new EmptyBorder(3, 8, 3, 8));
                value.putClientProperty("FlatLaf.style", "arc: 999");
            }
            rows.add(value, valueConstraints);
        }
        card.add(rows, BorderLayout.CENTER);
        card.revalidate();
        card.repaint();
    }

    private String statusLabel(String raw) {
        if (raw == null || raw.isBlank()) return "Chưa cập nhật";
        return switch (raw) {
            case "DangKham" -> "Đang khám";
            case "ChoKham" -> "Chờ khám";
            case "DaKham" -> "Đã khám";
            case "DaTiepNhan" -> "Đã tiếp nhận";
            case "Huy" -> "Đã hủy";
            default -> raw;
        };
    }

    private void confirmReception() {
        if (busy) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(
                this,
                "Xác nhận bệnh nhân đã đến và tạo lượt khám cho lịch hẹn " + appointmentId + "?",
                "Tiếp nhận bệnh nhân",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true, "Đang tạo lượt khám...");
        new SwingWorker<Long, Void>() {
            @Override
            protected Long doInBackground() throws TiepNhanException {
                return receptionBUS.receivePatient(session, appointmentId);
            }

            @Override
            protected void done() {
                try {
                    long visitId = get();
                    JOptionPane.showMessageDialog(
                            ReceptionDialog.this,
                            "Tiếp nhận thành công. Mã lượt khám: " + visitId,
                            "Tiếp nhận bệnh nhân",
                            JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    setBusy(false, "Quá trình tiếp nhận bị gián đoạn.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    setBusy(false, cause instanceof TiepNhanException
                            ? cause.getMessage()
                            : "Không thể tiếp nhận bệnh nhân.");
                }
            }
        }.execute();
    }

    private void setBusy(boolean value, String text) {
        busy = value;
        confirmButton.setEnabled(!value && detailsLoaded);
        cancelButton.setEnabled(!value);
        message.setForeground(value ? MainFrame.MUTED
                : detailsLoaded ? new Color(45, 130, 90) : new Color(190, 62, 62));
        message.setText(text);
    }

    private String formatTime(java.time.LocalDateTime value) {
        return value == null ? "Chưa cập nhật" : value.format(DATE_FORMAT);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "Chưa cập nhật" : value;
    }
}
