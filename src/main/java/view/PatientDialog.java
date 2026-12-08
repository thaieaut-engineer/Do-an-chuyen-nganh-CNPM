package view;

import bus.patient.BenhNhanBUS;
import bus.patient.PatientException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import model.auth.AuthenticatedSession;
import model.patient.BenhNhan;
import view.component.AppIcon;
import view.component.UIStyle;

final class PatientDialog extends JDialog {
    enum Mode { CREATE, EDIT, DETAILS }

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final AuthenticatedSession session;
    private final BenhNhanBUS patientBUS;
    private final BenhNhan patient;
    private final Mode mode;
    private final Consumer<String> onSaved;
    private final JTextField nameField = new JTextField();
    private final DatePickerField birthDateField = new DatePickerField();
    private final JComboBox<String> genderField = new JComboBox<>(new String[]{"", "Nam", "Nữ", "Khác"});
    private final JTextField documentField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField addressField = new JTextField();
    private final JLabel message = new JLabel(" ");
    private final JButton saveButton = new JButton();
    private boolean busy;

    PatientDialog(Frame owner, AuthenticatedSession session, BenhNhanBUS patientBUS,
            BenhNhan patient, Mode mode, Consumer<String> onSaved) {
        super(owner, title(mode), true);
        this.session = session;
        this.patientBUS = patientBUS;
        this.patient = patient;
        this.mode = mode;
        this.onSaved = onSaved;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setContentPane(createContent());
        setMinimumSize(new Dimension(760, mode == Mode.DETAILS ? 640 : 600));
        setSize(900, mode == Mode.DETAILS ? 700 : 640);
        setLocationRelativeTo(owner);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) { cancel(); }
        });
        if (patient != null) populateFields(patient);
    }

    private static String title(Mode mode) {
        return switch (mode) {
            case CREATE -> "Thêm bệnh nhân";
            case EDIT -> "Cập nhật bệnh nhân";
            case DETAILS -> "Chi tiết bệnh nhân";
        };
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(242, 246, 249));
        root.add(createHeader(), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(createFormContent());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(new Color(242, 246, 249));
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        root.add(scroll, BorderLayout.CENTER);

        boolean readOnly = mode == Mode.DETAILS;
        message.setForeground(new Color(190, 62, 62));
        message.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(new EmptyBorder(10, 20, 10, 20));
        footer.add(message, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton cancelButton = new JButton(readOnly ? "Đóng" : "Hủy");
        UIStyle.secondaryButton(cancelButton);
        standardizeButton(cancelButton);
        cancelButton.addActionListener(event -> cancel());
        buttons.add(cancelButton);
        if (!readOnly) {
            saveButton.setText(mode == Mode.CREATE ? "Thêm bệnh nhân" : "Lưu thay đổi");
            UIStyle.primaryButton(saveButton);
            standardizeButton(saveButton);
            saveButton.addActionListener(event -> save());
            buttons.add(saveButton);
        }
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(readOnly ? cancelButton : saveButton);
        return root;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(MainFrame.NAVY);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel(title(mode));
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        JLabel subtitle = new JLabel(mode == Mode.DETAILS
                ? "Thông tin hồ sơ bệnh nhân" : "Nhập đầy đủ thông tin để lưu hồ sơ bệnh nhân");
        subtitle.setForeground(new Color(190, 215, 226));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new javax.swing.BoxLayout(labels, javax.swing.BoxLayout.Y_AXIS));
        labels.add(title);
        labels.add(Box.createVerticalStrut(3));
        labels.add(subtitle);
        header.add(labels, BorderLayout.WEST);
        return header;
    }

    private JPanel createFormContent() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(14, 18, 14, 18));
        content.setLayout(new GridBagLayout());

        JPanel personal = createCard("01. THÔNG TIN CÁ NHÂN");
        JPanel personalGrid = cardGrid();
        int row = 0;
        if (mode != Mode.CREATE) addFieldGroup(personalGrid, row++, 0, "Mã bệnh nhân", valueLabel(patient.maBenhNhan()));
        if (mode == Mode.DETAILS) {
            addFieldGroup(personalGrid, row, 0, "Họ tên", valueLabel(patient.hoTen()));
            addFieldGroup(personalGrid, row++, 1, "Ngày sinh", valueLabel(displayDate(patient.ngaySinh())));
            addFieldGroup(personalGrid, row, 0, "Giới tính", valueLabel(emptyValue(patient.gioiTinh())));
            addFieldGroup(personalGrid, row++, 1, "Số giấy tờ", valueLabel(emptyValue(patient.soGiayTo())));
            addFieldGroup(personalGrid, row, 0, "Ngày tạo hồ sơ", valueLabel(patient.ngayTaoHoSo() == null
                    ? "Chưa cập nhật" : patient.ngayTaoHoSo().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))));
            addFieldGroup(personalGrid, row, 1, "Trạng thái", valueLabel(statusLabel(patient.trangThai())));
        } else {
            configureEditableFields();
            addFieldGroup(personalGrid, row, 0, "Họ tên *", nameField);
            addFieldGroup(personalGrid, row++, 1, "Ngày sinh", birthDateField);
            addFieldGroup(personalGrid, row, 0, "Giới tính", genderField);
            addFieldGroup(personalGrid, row, 1, "Số giấy tờ", documentField);
        }
        personal.add(personalGrid, BorderLayout.CENTER);
        GridBagConstraints cardConstraints = new GridBagConstraints();
        cardConstraints.gridx = 0;
        cardConstraints.gridy = 0;
        cardConstraints.weightx = 1;
        cardConstraints.weighty = 0;
        cardConstraints.fill = GridBagConstraints.HORIZONTAL;
        cardConstraints.anchor = GridBagConstraints.NORTH;
        content.add(personal, cardConstraints);

        JPanel contact = createCard("02. THÔNG TIN LIÊN HỆ");
        JPanel contactGrid = cardGrid();
        if (mode == Mode.DETAILS) {
            addFieldGroup(contactGrid, 0, 0, "Số điện thoại", valueLabel(emptyValue(patient.soDienThoai())));
            addFieldGroup(contactGrid, 0, 1, "Email", valueLabel(emptyValue(patient.email())));
            addFieldGroup(contactGrid, 1, 0, "Địa chỉ", valueLabel(emptyValue(patient.diaChi())), 2);
        } else {
            addFieldGroup(contactGrid, 0, 0, "Số điện thoại", phoneField);
            addFieldGroup(contactGrid, 0, 1, "Email", emailField);
            addFieldGroup(contactGrid, 1, 0, "Địa chỉ", addressField, 2);
        }
        contact.add(contactGrid, BorderLayout.CENTER);
        cardConstraints.gridy = 1;
        cardConstraints.insets = new Insets(12, 0, 0, 0);
        content.add(contact, cardConstraints);
        GridBagConstraints fillerConstraints = new GridBagConstraints();
        fillerConstraints.gridx = 0;
        fillerConstraints.gridy = 2;
        fillerConstraints.weightx = 1;
        fillerConstraints.weighty = 1;
        fillerConstraints.fill = GridBagConstraints.VERTICAL;
        content.add(Box.createVerticalGlue(), fillerConstraints);
        return content;
    }

    private JPanel createCard(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(14, 16, 14, 16)));
        JLabel heading = new JLabel(title);
        heading.setForeground(MainFrame.BLUE);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        card.add(heading, BorderLayout.NORTH);
        return card;
    }

    private JPanel cardGrid() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        return grid;
    }

    private void addFieldGroup(JPanel grid, int row, int column, String labelText, java.awt.Component field) {
        addFieldGroup(grid, row, column, labelText, field, 1);
    }

    private void addFieldGroup(JPanel grid, int row, int column, String labelText,
            java.awt.Component field, int span) {
        JPanel group = new JPanel(new BorderLayout(0, 5));
        group.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setForeground(MainFrame.TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        group.add(label, BorderLayout.NORTH);
        group.add(field, BorderLayout.CENTER);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column * 2;
        constraints.gridy = row;
        constraints.gridwidth = span == 2 ? 4 : 2;
        constraints.weightx = span == 2 ? 1 : 0.5;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, column == 0 ? 0 : 10, 10, 0);
        grid.add(group, constraints);
    }

    private void configureEditableFields() {
        for (JTextField field : new JTextField[]{nameField, documentField, phoneField, emailField, addressField}) {
            UIStyle.field(field);
            standardizeInput(field);
        }
        UIStyle.comboBox(genderField);
        genderField.setPreferredSize(new Dimension(0, 38));
        genderField.putClientProperty("FlatLaf.style", "arc: 8; focusWidth: 1; focusedBorderColor: #0D9488");
    }

    private JLabel valueLabel(String value) {
        JLabel label = new JLabel(emptyValue(value));
        label.setForeground(MainFrame.TEXT);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setBorder(new EmptyBorder(9, 11, 9, 11));
        label.setOpaque(true);
        label.setBackground(new Color(248, 250, 252));
        return label;
    }

    private String displayDate(LocalDate date) {
        return date == null ? "Chưa cập nhật" : date.format(DISPLAY_DATE);
    }

    private String emptyValue(String value) {
        return value == null || value.isBlank() ? "Chưa cập nhật" : value;
    }

    private void standardizeInput(JTextField field) {
        field.setPreferredSize(new Dimension(0, 38));
        field.setMinimumSize(new Dimension(0, 38));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.putClientProperty("FlatLaf.style", "arc: 8; focusWidth: 1; focusedBorderColor: #0D9488");
    }

    private void standardizeButton(JButton button) {
        int width = Math.max(button.getPreferredSize().width, 112);
        button.setPreferredSize(new Dimension(width, 38));
        button.setMinimumSize(new Dimension(0, 38));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        button.putClientProperty("FlatLaf.style", "arc: 8; focusWidth: 0");
    }

    private void populateFields(BenhNhan value) {
        if (mode == Mode.DETAILS) return;
        nameField.setText(value.hoTen());
        birthDateField.setDate(value.ngaySinh());
        genderField.setSelectedItem(value.gioiTinh() == null ? "" : value.gioiTinh());
        documentField.setText(value.soGiayTo() == null ? "" : value.soGiayTo());
        phoneField.setText(value.soDienThoai() == null ? "" : value.soDienThoai());
        emailField.setText(value.email() == null ? "" : value.email());
        addressField.setText(value.diaChi() == null ? "" : value.diaChi());
    }

    private String statusLabel(String status) {
        return "HoatDong".equals(status) ? "Đang hoạt động" : "Tạm khóa";
    }

    private void save() {
        if (busy) return;
        LocalDate birthDate;
        try {
            birthDate = birthDateField.getDate();
        } catch (DateTimeParseException exception) {
            message.setText("Ngày sinh phải theo định dạng dd/MM/yyyy.");
            return;
        }
        String gender = String.valueOf(genderField.getSelectedItem());
        BenhNhan updated = new BenhNhan(mode == Mode.CREATE ? null : patient.maBenhNhan(),
                nameField.getText(), birthDate, gender.isBlank() ? null : gender,
                documentField.getText(), phoneField.getText(), emailField.getText(), addressField.getText(),
                mode == Mode.EDIT ? patient.ngayTaoHoSo() : null,
                mode == Mode.EDIT ? patient.trangThai() : "HoatDong");
        setBusy(true);
        message.setForeground(MainFrame.MUTED);
        message.setText("Đang lưu hồ sơ...");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() throws PatientException {
                if (mode == Mode.CREATE) return patientBUS.create(session, updated);
                patientBUS.update(session, updated);
                return patient.maBenhNhan();
            }
            @Override protected void done() {
                try {
                    String patientId = get();
                    JOptionPane.showMessageDialog(PatientDialog.this,
                            mode == Mode.CREATE ? "Đã thêm bệnh nhân với mã " + patientId + "."
                                    : "Thông tin bệnh nhân đã được cập nhật.",
                            title(mode), JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                    onSaved.accept(patientId);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    message.setText("Quá trình lưu bị gián đoạn. Vui lòng thử lại.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    message.setText(cause instanceof PatientException ? cause.getMessage()
                            : "Không thể lưu hồ sơ bệnh nhân. Vui lòng thử lại.");
                } finally {
                    if (isDisplayable()) setBusy(false);
                }
            }
        }.execute();
    }

    private void setBusy(boolean value) {
        busy = value;
        saveButton.setEnabled(!value);
        saveButton.setText(value ? "Đang lưu..." : mode == Mode.CREATE ? "Thêm bệnh nhân" : "Lưu thay đổi");
    }

    private void cancel() {
        if (!busy) dispose();
    }

    private static final class DatePickerField extends JPanel {
        private final JTextField editor = new JTextField();
        private final JButton picker = new JButton(new AppIcon("calendar", MainFrame.MUTED, 15));

        DatePickerField() {
            super(new BorderLayout(6, 0));
            setOpaque(false);
            UIStyle.field(editor);
            editor.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy");
            editor.setPreferredSize(new Dimension(0, 38));
            picker.setToolTipText("Chọn ngày sinh");
            picker.setBorderPainted(false);
            picker.setContentAreaFilled(false);
            picker.setFocusPainted(false);
            picker.setPreferredSize(new Dimension(34, 36));
            picker.addActionListener(event -> chooseDate());
            add(editor, BorderLayout.CENTER);
            add(picker, BorderLayout.EAST);
        }

        void setDate(LocalDate date) {
            editor.setText(date == null ? "" : date.format(DISPLAY_DATE));
        }

        LocalDate getDate() {
            String value = editor.getText().trim();
            return value.isEmpty() ? null : LocalDate.parse(value, DISPLAY_DATE);
        }

        private void chooseDate() {
            String value = JOptionPane.showInputDialog(this,
                    "Nhập ngày theo định dạng dd/MM/yyyy:", "Chọn ngày sinh", JOptionPane.PLAIN_MESSAGE);
            if (value == null || value.isBlank()) return;
            try {
                LocalDate.parse(value.trim(), DISPLAY_DATE);
                editor.setText(value.trim());
            } catch (DateTimeParseException exception) {
                JOptionPane.showMessageDialog(this,
                        "Ngày sinh phải theo định dạng dd/MM/yyyy.",
                        "Định dạng ngày không hợp lệ", JOptionPane.WARNING_MESSAGE);
            }
        }
    }
}
