package view;

import bus.insurance.InsuranceBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JDialog;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SpinnerDateModel;
import model.auth.AuthenticatedSession;
import model.insurance.InsuranceModels.Card;
import model.insurance.InsuranceModels.CardDraft;
import model.insurance.InsuranceModels.PatientOption;
import view.component.UIStyle;

final class InsuranceDialog extends JDialog {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final AuthenticatedSession session;
    private final InsuranceBUS bus;
    private final Card editing;
    private final JComboBox<PatientOption> patient = new JComboBox<>();
    private final JTextField number = new JTextField();
    private final JTextField name = new JTextField();
    private final JSpinner birth = datePicker();
    private final JTextField facility = new JTextField();
    private final JSpinner from = datePicker();
    private final JSpinner to = datePicker();
    private final JTextField coverage = new JTextField("80");
    private final JComboBox<String> status = new JComboBox<>(new String[]{
        "ChuaXacThuc", "HopLe", "HetHan", "KhongHopLe", "ChoXacMinh"});

    InsuranceDialog(Window owner, AuthenticatedSession session, InsuranceBUS bus, Card editing) {
        super(owner, editing == null ? "Thêm thẻ BHYT" : "Cập nhật thẻ BHYT",
                ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.bus = bus;
        this.editing = editing;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(720, 520));
        setSize(820, 600);
        setLocationRelativeTo(owner);
        build();
        load();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MainFrame.PAGE);
        root.add(header(), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        JPanel cards = new JPanel(new GridLayout(1, 2, 10, 0));
        cards.setOpaque(false);
        cards.add(patientCard());
        cards.add(insuranceCard());
        content.add(cards, BorderLayout.NORTH);
        JPanel scrollContent = new JPanel(new BorderLayout());
        scrollContent.setOpaque(false);
        scrollContent.add(content, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(scrollContent);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(MainFrame.PAGE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(MainFrame.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(editing == null ? "Thêm thẻ bảo hiểm y tế" : "Cập nhật thẻ bảo hiểm y tế");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Nhập thông tin bệnh nhân và thẻ BHYT");
        subtitle.setForeground(new Color(0xCBD5E1));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        labels.add(title);
        labels.add(Box.createVerticalStrut(3));
        labels.add(subtitle);
        header.add(labels, BorderLayout.WEST);
        return header;
    }

    private JPanel patientCard() {
        JPanel card = card();
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 8));
        fields.setOpaque(false);
        fields.add(field("Bệnh nhân *", patient));
        fields.add(field("Họ tên trên thẻ", name));
        fields.add(field("Ngày sinh", birth));
        UIStyle.comboBox(patient);
        UIStyle.field(name);
        name.setEditable(false);
        name.setBackground(new Color(0xF1F5F9));
        card.add(sectionTitle("01. THÔNG TIN BỆNH NHÂN"), BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        patient.addActionListener(e -> fillPatient());
        return card;
    }

    private JPanel insuranceCard() {
        JPanel card = card();
        JPanel fields = new JPanel(new GridLayout(0, 2, 10, 8));
        fields.setOpaque(false);
        fields.add(field("Số thẻ *", number));
        fields.add(field("Nơi đăng ký KCB", facility));
        fields.add(field("Từ ngày", from));
        fields.add(field("Đến ngày", to));
        fields.add(field("Mức hưởng (%)", coverage));
        fields.add(field("Trạng thái", status));
        for (JTextField field : new JTextField[]{number, facility, coverage}) UIStyle.field(field);
        UIStyle.comboBox(status);
        status.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                label.setText(statusLabel(value == null ? "" : value.toString()));
                return label;
            }
        });
        card.add(sectionTitle("02. THÔNG TIN THẺ BHYT"), BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        return card;
    }

    private JPanel card() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 14, 14)));
        return card;
    }

    private JLabel sectionTitle(String text) {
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
        JLabel note = new JLabel("Thẻ mới được lưu ở trạng thái Chưa xác thực.");
        note.setForeground(MainFrame.MUTED);
        footer.add(note, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = new JButton("Hủy");
        JButton save = new JButton(editing == null ? "Thêm thẻ" : "Lưu thay đổi");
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

    private void load() {
        try {
            List<PatientOption> patients = bus.patients(session);
            patient.setModel(new DefaultComboBoxModel<>(patients.toArray(PatientOption[]::new)));
            if (editing != null) {
                number.setText(editing.cardNumber());
                name.setText(editing.nameOnCard());
                setDate(birth, editing.birthDate());
                facility.setText(editing.facility());
                setDate(from, editing.fromDate());
                setDate(to, editing.toDate());
                coverage.setText(editing.coverage() == null ? "" : editing.coverage().toPlainString());
                status.setSelectedItem(editing.status());
                for (int i = 0; i < patients.size(); i++) {
                    if (patients.get(i).id().equals(editing.patientId())) {
                        patient.setSelectedIndex(i);
                        break;
                    }
                }
            } else {
                status.setSelectedItem("ChuaXacThuc");
                fillPatient();
            }
        } catch (RuntimeException e) {
            UIStyle.showError(this, e.getMessage());
        }
    }

    private void fillPatient() {
        PatientOption selected = (PatientOption) patient.getSelectedItem();
        if (selected == null || editing != null) return;
        name.setText(selected.name());
        setDate(birth, selected.birthDate());
    }

    private void save() {
        try {
            PatientOption selected = (PatientOption) patient.getSelectedItem();
            if (selected == null) throw new IllegalArgumentException("Vui lòng chọn bệnh nhân.");
            CardDraft draft = new CardDraft(editing == null ? 0 : editing.id(), selected.id(),
                    number.getText().trim(), name.getText().trim(), readDate(birth), facility.getText().trim(),
                    readDate(from), readDate(to), new java.math.BigDecimal(coverage.getText().trim()),
                    (String) status.getSelectedItem());
            bus.save(session, draft);
            UIStyle.showSuccess(this, "Đã lưu thẻ BHYT thành công.");
            dispose();
        } catch (Exception e) {
            UIStyle.showError(this, e.getMessage());
        }
    }

    private static JSpinner datePicker() {
        JSpinner spinner = new JSpinner(new SpinnerDateModel());
        UIStyle.dateSpinner(spinner, "dd/MM/yyyy");
        return spinner;
    }

    private static void setDate(JSpinner spinner, LocalDate date) {
        JFormattedTextField field = ((JSpinner.DateEditor) spinner.getEditor()).getTextField();
        if (date == null) {
            field.setText("");
        } else {
            spinner.setValue(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        }
    }

    private static LocalDate readDate(JSpinner spinner) throws ParseException {
        JFormattedTextField field = ((JSpinner.DateEditor) spinner.getEditor()).getTextField();
        if (field.getText() == null || field.getText().isBlank()) return null;
        field.commitEdit();
        Date value = (Date) spinner.getValue();
        return value == null ? null : value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String statusLabel(String code) {
        return switch (code) {
            case "HopLe" -> "Hợp lệ";
            case "HetHan" -> "Hết hạn";
            case "KhongHopLe" -> "Không hợp lệ";
            case "ChoXacMinh" -> "Chờ xác minh";
            case "ChuaXacThuc" -> "Chưa xác thực";
            default -> code == null || code.isBlank() ? "Chưa xác định" : code;
        };
    }
}
