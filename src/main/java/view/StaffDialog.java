package view;

import bus.staff.StaffBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.io.File;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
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
    private final JTextField id = new JTextField();
    private final JTextField name = new JTextField();
    private final JSpinner birth = datePicker();
    private final JTextField phone = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField address = new JTextField();
    private final JSpinner start = datePicker();
    private final JTextField avatarPath = new JTextField();
    private final JComboBox<String> gender = new JComboBox<>(new String[]{"Nam", "Nữ", "Khác"});
    private final JComboBox<String> status = new JComboBox<>(new String[]{"ThuViec", "DangLam", "TamNghi", "DaNghi"});
    private final JComboBox<Option> department = new JComboBox<>();
    private final JComboBox<Option> title = new JComboBox<>();
    private final JComboBox<Option> specialty = new JComboBox<>();
    private final JComboBox<String> degree = new JComboBox<>(new String[]{"", "Bác sĩ", "Thạc sĩ", "Tiến sĩ", "Cử nhân", "Dược sĩ"});
    private final JTextField specialtyText = new JTextField();
    private final JTextField license = new JTextField();
    private final JLabel avatarPreview = new JLabel("NV", SwingConstants.CENTER);

    StaffDialog(Window owner, AuthenticatedSession session, StaffBUS bus, Staff editing, boolean doctor) {
        super(owner, editing == null ? (doctor ? "Thêm bác sĩ" : "Thêm nhân viên")
                : (doctor ? "Cập nhật bác sĩ" : "Cập nhật nhân viên"), ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.bus = bus;
        this.editing = editing;
        this.doctor = doctor;
        loadCatalogs();
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(build());
        Dimension available = availableSize(owner);
        int width = Math.min(980, Math.max(720, available.width - 32));
        int height = Math.min(doctor ? 720 : 620, Math.max(500, available.height - 32));
        setMinimumSize(new Dimension(Math.min(820, width), Math.min(580, height)));
        setSize(width, height);
        setLocationRelativeTo(owner);
    }

    private static Dimension availableSize(Window owner) {
        GraphicsConfiguration configuration = owner == null
                ? GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration()
                : owner.getGraphicsConfiguration();
        Rectangle bounds = configuration.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        return new Dimension(bounds.width - insets.left - insets.right,
                bounds.height - insets.top - insets.bottom);
    }

    private JPanel build() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MainFrame.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        JPanel columns = new JPanel(new GridLayout(1, 2, 10, 0));
        columns.setOpaque(false);
        columns.add(personalCard());
        columns.add(employmentCard());
        columns.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        columns.setAlignmentX(LEFT_ALIGNMENT);
        content.add(columns);
        content.add(Box.createVerticalStrut(10));
        JPanel lower = new JPanel(new GridLayout(1, doctor ? 2 : 1, 10, 0));
        lower.setOpaque(false);
        if (doctor) lower.add(professionalCard());
        lower.add(avatarCard());
        lower.setAlignmentX(LEFT_ALIGNMENT);
        lower.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        content.add(lower);
        JPanel scrollContent = new JPanel(new BorderLayout());
        scrollContent.setOpaque(false);
        scrollContent.add(content, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(scrollContent);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(MainFrame.PAGE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        applyStyles();
        populate();
        return root;
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(MainFrame.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(editing == null ? "Thêm nhân viên" : "Cập nhật nhân viên");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Quản lý hồ sơ, công việc và thông tin chuyên môn");
        subtitle.setForeground(new Color(0xCBD5E1));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        labels.add(title);
        labels.add(Box.createVerticalStrut(3));
        labels.add(subtitle);
        header.add(labels, BorderLayout.WEST);
        return header;
    }

    private JPanel personalCard() {
        JPanel card = card();
        JPanel fields = new JPanel(new BorderLayout(0, 8));
        fields.setOpaque(false);
        JPanel twoColumns = new JPanel(new GridLayout(3, 2, 10, 8));
        twoColumns.setOpaque(false);
        twoColumns.add(field("Mã nhân viên *", id));
        twoColumns.add(field("Họ tên *", name));
        twoColumns.add(field("Ngày sinh", birth));
        twoColumns.add(field("Giới tính", gender));
        twoColumns.add(field("Điện thoại", phone));
        twoColumns.add(field("Email", email));
        fields.add(twoColumns, BorderLayout.CENTER);
        fields.add(field("Địa chỉ", address), BorderLayout.SOUTH);
        card.add(section("01. THÔNG TIN CÁ NHÂN"), BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        return card;
    }

    private JPanel employmentCard() {
        JPanel card = card();
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 8));
        fields.setOpaque(false);
        fields.add(field("Ngày bắt đầu *", start));
        fields.add(field("Trạng thái", status));
        fields.add(field("Bộ phận", department));
        fields.add(field("Chức danh", title));
        card.add(section("02. THÔNG TIN CÔNG VIỆC"), BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        return card;
    }

    private JPanel professionalCard() {
        JPanel card = card();
        JPanel fields = new JPanel(new GridLayout(0, 2, 10, 8));
        fields.setOpaque(false);
        fields.add(field("Học vị", degree));
        fields.add(field("Chuyên môn", specialtyText));
        fields.add(field("Chuyên khoa", specialty));
        fields.add(field("Chứng chỉ hành nghề", license));
        card.add(section("03. THÔNG TIN CHUYÊN MÔN"), BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        return card;
    }

    private JPanel avatarCard() {
        JPanel card = card();
        card.setMinimumSize(new Dimension(220, 150));
        card.setPreferredSize(new Dimension(290, 170));
        avatarPreview.setPreferredSize(new Dimension(84, 84));
        avatarPreview.setOpaque(true);
        avatarPreview.setBackground(new Color(0xD9F7F2));
        avatarPreview.setForeground(UIStyle.PRIMARY_DARK);
        avatarPreview.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        JPanel previewWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        previewWrap.setOpaque(false);
        previewWrap.add(avatarPreview);
        center.add(previewWrap, BorderLayout.NORTH);
        avatarPath.putClientProperty("JTextField.placeholderText", "Chưa chọn ảnh đại diện");
        avatarPath.setEditable(false);
        UIStyle.field(avatarPath);
        JButton choose = new JButton("Chọn ảnh");
        UIStyle.secondaryButton(choose);
        UIStyle.compactButton(choose, 36);
        choose.addActionListener(e -> chooseAvatar());
        JPanel fileRow = new JPanel(new BorderLayout(6, 0));
        fileRow.setOpaque(false);
        fileRow.add(avatarPath, BorderLayout.CENTER);
        fileRow.add(choose, BorderLayout.EAST);
        center.add(fileRow, BorderLayout.CENTER);
        card.add(section("04. ẢNH ĐẠI DIỆN"), BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        return card;
    }

    private JPanel card() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 14, 14)));
        return card;
    }

    private JLabel section(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        label.setForeground(UIStyle.PRIMARY);
        return label;
    }

    private JPanel field(String label, java.awt.Component component) {
        JPanel row = new JPanel(new BorderLayout(0, 4));
        row.setOpaque(false);
        JLabel title = new JLabel(label);
        title.setFont(new Font("Segoe UI", Font.BOLD, 11));
        title.setForeground(MainFrame.TEXT);
        row.add(title, BorderLayout.NORTH);
        row.add(component, BorderLayout.CENTER);
        return row;
    }

    private JPanel footer() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, MainFrame.BORDER),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)));
        JLabel note = new JLabel("Các trường có dấu * là bắt buộc.");
        note.setForeground(MainFrame.MUTED);
        footer.add(note, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = new JButton("Hủy");
        JButton save = new JButton(editing == null ? "Thêm nhân viên" : "Lưu thay đổi");
        UIStyle.secondaryButton(cancel);
        UIStyle.primaryButton(save);
        UIStyle.compactButton(cancel, 36);
        UIStyle.compactButton(save, 36);
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> save());
        actions.add(cancel);
        actions.add(save);
        footer.add(actions, BorderLayout.EAST);
        getRootPane().setDefaultButton(save);
        return footer;
    }

    private void applyStyles() {
        for (JTextField field : new JTextField[]{id, name, phone, email, address, specialtyText, license}) UIStyle.field(field);
        UIStyle.comboBox(gender); UIStyle.comboBox(status); UIStyle.comboBox(department);
        UIStyle.comboBox(title); UIStyle.comboBox(specialty); UIStyle.comboBox(degree);
        UIStyle.dateSpinner(birth, "dd/MM/yyyy");
        UIStyle.dateSpinner(start, "dd/MM/yyyy");
        id.setEnabled(editing == null);
        status.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                label.setText(statusLabel(value == null ? "" : value.toString()));
                return label;
            }
        });
    }

    private void chooseAvatar() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn ảnh đại diện");
        chooser.setFileFilter(new FileNameExtensionFilter("Ảnh (*.png, *.jpg, *.jpeg)", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            avatarPath.setText(chooser.getSelectedFile().getAbsolutePath());
            updateAvatar();
        }
    }

    private void loadCatalogs() {
        try {
            for (Option x : bus.departments(session)) department.addItem(x);
            for (Option x : bus.titles(session)) title.addItem(x);
            for (Option x : bus.specialties(session)) specialty.addItem(x);
        } catch (Exception e) { UIStyle.showError(this, e.getMessage()); }
    }

    private void populate() {
        if (editing == null) {
            setDate(birth, null);
            setDate(start, LocalDate.now());
            status.setSelectedItem("ThuViec");
            updateAvatar();
            return;
        }
        id.setText(editing.id()); name.setText(editing.name()); setDate(birth, editing.birth());
        gender.setSelectedItem(editing.gender()); phone.setText(editing.phone()); email.setText(editing.email());
        address.setText(editing.address()); setDate(start, editing.startDate()); status.setSelectedItem(editing.status());
        select(department, editing.departmentId()); select(title, editing.titleId()); degree.setSelectedItem(editing.degree());
        specialtyText.setText(editing.specialty()); select(specialty, editing.specialtyId()); license.setText(editing.license());
        avatarPath.setText(editing.avatarPath()); updateAvatar();
    }

    private void save() {
        try {
            Option dep = (Option) department.getSelectedItem();
            Option tit = (Option) title.getSelectedItem();
            Option spec = (Option) specialty.getSelectedItem();
            StaffDraft draft = new StaffDraft(id.getText().trim(), name.getText().trim(), readDate(birth),
                    (String) gender.getSelectedItem(), phone.getText().trim(), email.getText().trim(), address.getText().trim(),
                    readDate(start), (String) status.getSelectedItem(), dep == null ? "" : dep.id(),
                    tit == null ? "" : tit.id(), (String) degree.getSelectedItem(), specialtyText.getText().trim(),
                    spec == null ? "" : spec.id(), license.getText().trim(), avatarPath.getText().trim());
            bus.save(session, draft, doctor);
            UIStyle.showSuccess(this, "Đã lưu hồ sơ nhân sự.");
            dispose();
        } catch (Exception e) { UIStyle.showError(this, e.getMessage()); }
    }

    private void updateAvatar() {
        String path = avatarPath.getText();
        if (path != null && !path.isBlank() && new File(path).isFile()) {
            Image image = new javax.swing.ImageIcon(path).getImage().getScaledInstance(84, 84, Image.SCALE_SMOOTH);
            avatarPreview.setIcon(new javax.swing.ImageIcon(image));
            avatarPreview.setText("");
        } else {
            avatarPreview.setIcon(null);
            String value = name.getText() == null ? "NV" : name.getText().trim();
            avatarPreview.setText(value.isEmpty() ? "NV" : value.substring(0, Math.min(2, value.length())).toUpperCase());
        }
    }

    private static void select(JComboBox<Option> box, String id) {
        for (int i = 0; i < box.getItemCount(); i++) if (box.getItemAt(i).id().equals(id)) { box.setSelectedIndex(i); return; }
    }

    private static JSpinner datePicker() { return new JSpinner(new SpinnerDateModel()); }

    private static void setDate(JSpinner spinner, LocalDate date) {
        JFormattedTextField field = ((JSpinner.DateEditor) spinner.getEditor()).getTextField();
        if (date == null) field.setText("");
        else spinner.setValue(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    private static LocalDate readDate(JSpinner spinner) throws java.text.ParseException {
        JFormattedTextField field = ((JSpinner.DateEditor) spinner.getEditor()).getTextField();
        if (field.getText() == null || field.getText().isBlank()) return null;
        field.commitEdit();
        Date value = (Date) spinner.getValue();
        return value == null ? null : value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String statusLabel(String code) {
        return switch (code) {
            case "DangLam" -> "Đang làm việc";
            case "ThuViec" -> "Thử việc";
            case "TamNghi" -> "Tạm nghỉ";
            case "DaNghi" -> "Đã nghỉ";
            default -> code == null || code.isBlank() ? "Chưa xác định" : code;
        };
    }
}
