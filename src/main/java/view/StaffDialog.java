package view;

import bus.staff.StaffBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import model.auth.AuthenticatedSession;
import model.staff.StaffModels.Option;
import model.staff.StaffModels.Staff;
import model.staff.StaffModels.StaffDraft;
import view.component.UIStyle;

final class StaffDialog extends JDialog {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final AuthenticatedSession session;
    private final StaffBUS bus;
    private final Staff editing;
    private final boolean doctor;
    private final JTextField id = new JTextField(), name = new JTextField(), birth = new JTextField();
    private final JTextField phone = new JTextField(), email = new JTextField(), address = new JTextField();
    private final JTextField start = new JTextField(), avatarPath = new JTextField();
    private final JComboBox<String> gender = new JComboBox<>(new String[]{"Nam", "Nữ", "Khác"});
    private final JComboBox<String> status = new JComboBox<>(new String[]{"ThuViec", "DangLam", "TamNghi", "DaNghi"});
    private final JComboBox<Option> department = new JComboBox<>(), title = new JComboBox<>(), specialty = new JComboBox<>();
    private final JComboBox<String> degree = new JComboBox<>(new String[]{"", "Bác sĩ", "Thạc sĩ", "Tiến sĩ", "Cử nhân", "Dược sĩ"});
    private final JTextField specialtyText = new JTextField(), license = new JTextField();

    StaffDialog(Window owner, AuthenticatedSession session, StaffBUS bus, Staff editing, boolean doctor) {
        super(owner, editing == null ? "Thêm nhân viên" : "Cập nhật nhân viên", ModalityType.APPLICATION_MODAL);
        this.session = session; this.bus = bus; this.editing = editing; this.doctor = doctor;
        loadCatalogs(); setContentPane(build()); setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(620, doctor ? 600 : 500)); setSize(720, doctor ? 720 : 620);
        setLocationRelativeTo(null);
    }

    private JPanel build() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(new Color(0xF6F8FA)); root.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE); form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIStyle.BORDER), BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        int row = 0;
        row = section(form, row, "Thông tin cá nhân");
        row(form, row++, "Mã nhân viên *", id); row(form, row++, "Họ tên *", name); row(form, row++, "Ngày sinh", birth);
        row(form, row++, "Giới tính", gender); row(form, row++, "Điện thoại", phone); row(form, row++, "Email", email); row(form, row++, "Địa chỉ", address);
        row = section(form, row, "Thông tin công việc");
        row(form, row++, "Ngày bắt đầu *", start); row(form, row++, "Trạng thái", status);
        row(form, row++, "Bộ phận", department); row(form, row++, "Chức danh", title);
        if (doctor) {
            row = section(form, row, "Thông tin chuyên môn");
            row(form, row++, "Học vị", degree); row(form, row++, "Chuyên môn", specialtyText);
            row(form, row++, "Chuyên khoa", specialty); row(form, row++, "Chứng chỉ hành nghề", license);
        }
        section(form, row, "Ảnh đại diện"); row(form, row + 1, "Tệp ảnh", avatarChooser());
        applyStyles(); populate();
        JScrollPane scroll = new JScrollPane(form); scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false); scroll.getViewport().setOpaque(false); scroll.getVerticalScrollBar().setUnitIncrement(14);
        root.add(scroll, BorderLayout.CENTER);
        JButton cancel = new JButton("Hủy"), save = new JButton(editing == null ? "Thêm nhân viên" : "Lưu thay đổi");
        UIStyle.secondaryButton(cancel); UIStyle.primaryButton(save); cancel.addActionListener(e -> dispose()); save.addActionListener(e -> save());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false); actions.add(cancel); actions.add(save);
        root.add(actions, BorderLayout.SOUTH); getRootPane().setDefaultButton(save); return root;
    }

    private void applyStyles() {
        for (JTextField field : new JTextField[]{id, name, birth, phone, email, address, start, specialtyText, license, avatarPath}) UIStyle.field(field);
        UIStyle.comboBox(gender); UIStyle.comboBox(status); UIStyle.comboBox(department); UIStyle.comboBox(title); UIStyle.comboBox(specialty); UIStyle.comboBox(degree);
        birth.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy"); start.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy"); avatarPath.setEditable(false);
    }

    private int section(JPanel panel, int row, String text) {
        JLabel label = new JLabel(text); label.setFont(new Font("Segoe UI", Font.BOLD, 13)); label.setForeground(UIStyle.PRIMARY_DARK);
        label.setBorder(BorderFactory.createEmptyBorder(8, 0, 3, 0)); GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = row; c.gridwidth = 2; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.WEST; panel.add(label, c); return row + 1;
    }

    private void row(JPanel panel, int row, String labelText, Component field) {
        JLabel label = new JLabel(labelText); label.setFont(new Font("Segoe UI", Font.BOLD, 12)); label.setForeground(MainFrame.TEXT);
        GridBagConstraints a = new GridBagConstraints(); a.gridx = 0; a.gridy = row; a.anchor = GridBagConstraints.WEST; a.insets = new Insets(4, 0, 4, 16); panel.add(label, a);
        if (field instanceof JTextField textField) textField.setPreferredSize(new Dimension(0, 34));
        if (field instanceof JComboBox<?> comboBox) comboBox.setPreferredSize(new Dimension(0, 34));
        GridBagConstraints b = new GridBagConstraints(); b.gridx = 1; b.gridy = row; b.weightx = 1; b.fill = GridBagConstraints.HORIZONTAL; b.insets = new Insets(4, 0, 4, 0); panel.add(field, b);
    }

    private JPanel avatarChooser() {
        JPanel panel = new JPanel(new BorderLayout(8, 0)); panel.setOpaque(false); avatarPath.putClientProperty("JTextField.placeholderText", "Chưa chọn ảnh đại diện");
        JButton choose = new JButton("Chọn ảnh..."); UIStyle.secondaryButton(choose); choose.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(); chooser.setDialogTitle("Chọn ảnh đại diện"); chooser.setFileFilter(new FileNameExtensionFilter("Ảnh (*.png, *.jpg, *.jpeg)", "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) avatarPath.setText(chooser.getSelectedFile().getAbsolutePath());
        }); panel.add(avatarPath, BorderLayout.CENTER); panel.add(choose, BorderLayout.EAST); return panel;
    }

    private void loadCatalogs() { try { for (Option x : bus.departments(session)) department.addItem(x); for (Option x : bus.titles(session)) title.addItem(x); for (Option x : bus.specialties(session)) specialty.addItem(x); } catch (Exception e) { UIStyle.showError(this, e.getMessage()); } }

    private void populate() {
        if (editing == null) { start.setText(DATE.format(LocalDate.now())); return; }
        id.setText(editing.id()); id.setEnabled(false); name.setText(editing.name()); birth.setText(format(editing.birth())); gender.setSelectedItem(editing.gender()); phone.setText(editing.phone()); email.setText(editing.email()); address.setText(editing.address()); start.setText(format(editing.startDate())); status.setSelectedItem(editing.status()); select(department, editing.departmentId()); select(title, editing.titleId()); degree.setSelectedItem(editing.degree()); specialtyText.setText(editing.specialty()); select(specialty, editing.specialtyId()); license.setText(editing.license()); avatarPath.setText(editing.avatarPath());
    }

    private void save() { try { Option dep = (Option) department.getSelectedItem(), tit = (Option) title.getSelectedItem(), spec = (Option) specialty.getSelectedItem(); StaffDraft d = new StaffDraft(id.getText().trim(), name.getText().trim(), parse(birth.getText()), (String) gender.getSelectedItem(), phone.getText().trim(), email.getText().trim(), address.getText().trim(), parse(start.getText()), (String) status.getSelectedItem(), dep == null ? "" : dep.id(), tit == null ? "" : tit.id(), (String) degree.getSelectedItem(), specialtyText.getText().trim(), spec == null ? "" : spec.id(), license.getText().trim(), avatarPath.getText().trim()); bus.save(session, d, doctor); UIStyle.showSuccess(this, "Đã lưu hồ sơ nhân sự."); dispose(); } catch (Exception e) { UIStyle.showError(this, e.getMessage()); } }

    private static void select(JComboBox<Option> box, String id) { for (int i = 0; i < box.getItemCount(); i++) if (box.getItemAt(i).id().equals(id)) { box.setSelectedIndex(i); return; } }
    private static LocalDate parse(String value) { return value == null || value.isBlank() ? null : LocalDate.parse(value.trim(), DATE); }
    private static String format(LocalDate value) { return value == null ? "" : DATE.format(value); }
}
