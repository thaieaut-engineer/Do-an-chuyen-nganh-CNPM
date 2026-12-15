package view;

import bus.chemical.ChemicalBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.Window;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import model.auth.AuthenticatedSession;
import model.chemical.ChemicalModels.Chemical;
import model.chemical.ChemicalModels.ChemicalDraft;
import view.component.UIStyle;

final class ChemicalDialog extends JDialog {
    private final ChemicalBUS bus;
    private final AuthenticatedSession session;
    private final Chemical original;
    private final Consumer<Boolean> saved;
    private final JTextField id;
    private final JTextField name;
    private final JTextField concentration;
    private final JTextField unit;
    private final JTextField manufacturer;
    private final JTextArea description;
    private final JComboBox<String> status;

    ChemicalDialog(Window owner, ChemicalBUS bus, AuthenticatedSession session,
            Chemical original, Consumer<Boolean> saved) {
        super(owner, original == null ? "Thêm hóa chất" : "Chỉnh sửa hóa chất", ModalityType.APPLICATION_MODAL);
        this.bus = bus;
        this.session = session;
        this.original = original;
        this.saved = saved;
        id = field(original == null ? "" : original.id(), "Nhập mã hóa chất");
        name = field(original == null ? "" : original.name(), "Nhập tên hóa chất");
        concentration = field(original == null ? "" : original.concentration(), "Ví dụ: 70%");
        unit = field(original == null ? "" : original.unit(), "Ví dụ: Chai, Lọ");
        manufacturer = field(original == null ? "" : original.manufacturer(), "Nhập hãng sản xuất");
        description = new JTextArea(original == null ? "" : safe(original.description()));
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(UIStyle.BODY_FONT);
        description.setForeground(UIStyle.TEXT);
        description.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        status = new JComboBox<>(new String[]{"DangSuDung", "NgungSuDung"});
        status.setSelectedItem(original == null ? "DangSuDung" : original.status());
        status.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean selected, boolean focused) {
                return super.getListCellRendererComponent(list, statusLabel(value == null ? "" : value.toString()),
                        index, selected, focused);
            }
        });
        id.setEditable(original == null);
        build();
    }

    private JTextField field(String value, String placeholder) {
        JTextField field = new JTextField(value);
        field.putClientProperty("JTextField.placeholderText", placeholder);
        UIStyle.field(field);
        field.setPreferredSize(new Dimension(0, 38));
        field.setMinimumSize(new Dimension(0, 38));
        return field;
    }

    private void build() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(root());
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(680, 500));
        setSize(Math.min(820, Math.max(680, screen.width - 120)), Math.min(620, Math.max(500, screen.height - 120)));
        setLocationRelativeTo(getOwner());
    }

    private JPanel root() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        addSection(content, section("01. THÔNG TIN HÓA CHẤT", form()), 0, false);
        addSection(content, section("02. THÔNG TIN BỔ SUNG", descriptionForm()), 1, true);
        JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UIStyle.PAGE);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        return root;
    }

    private void addSection(JPanel parent, JPanel section, int row, boolean gap) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = row; c.gridwidth = GridBagConstraints.REMAINDER;
        c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(gap ? 12 : 0, 0, 0, 0);
        parent.add(section, c);
    }

    private JPanel header() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setBackground(UIStyle.NAVY);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(original == null ? "Thêm hóa chất" : "Chỉnh sửa hóa chất");
        title.setFont(UIStyle.TITLE_FONT);
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel(original == null ? "Thêm hóa chất mới vào danh mục quản lý kho"
                : "Cập nhật thông tin hóa chất trong danh mục");
        subtitle.setFont(UIStyle.BODY_FONT);
        subtitle.setForeground(new Color(205, 218, 232));
        labels.add(title);
        labels.add(Box.createVerticalStrut(3));
        labels.add(subtitle);
        panel.add(labels, BorderLayout.CENTER);
        JLabel icon = new JLabel("⚗");
        icon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 25));
        icon.setForeground(new Color(0x8FE5DF));
        panel.add(icon, BorderLayout.EAST);
        return panel;
    }

    private JPanel form() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addField(form, "Mã hóa chất *", id, 0, 0, 1);
        addField(form, "Tên hóa chất *", name, 1, 0, 1);
        addField(form, "Nồng độ", concentration, 0, 1, 1);
        addField(form, "Đơn vị tính", unit, 1, 1, 1);
        addField(form, "Hãng sản xuất", manufacturer, 0, 2, 2);
        addField(form, "Trạng thái", status, 0, 3, 1);
        return form;
    }

    private JPanel descriptionForm() {
        JPanel form = new JPanel(new BorderLayout(0, 6));
        form.setOpaque(false);
        JLabel label = new JLabel("Mô tả");
        label.setFont(UIStyle.LABEL_FONT);
        label.setForeground(UIStyle.TEXT);
        JScrollPane scroll = new JScrollPane(description);
        scroll.setPreferredSize(new Dimension(0, 100));
        scroll.setMinimumSize(new Dimension(0, 80));
        scroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        form.add(label, BorderLayout.NORTH);
        form.add(scroll, BorderLayout.CENTER);
        return form;
    }

    private void addField(JPanel parent, String labelText, java.awt.Component field,
            int column, int row, int span) {
        JPanel item = new JPanel(new BorderLayout(0, 5));
        item.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(UIStyle.LABEL_FONT);
        label.setForeground(UIStyle.TEXT);
        item.add(label, BorderLayout.NORTH);
        item.add(field, BorderLayout.CENTER);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column; c.gridy = row; c.gridwidth = span; c.weightx = span; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, column == 1 ? 8 : 0, 10, 0);
        parent.add(item, c);
    }

    private JPanel section(String title, JPanel content) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 14));
        heading.setForeground(UIStyle.PRIMARY_DARK);
        panel.add(heading, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private JPanel footer() {
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIStyle.BORDER),
                BorderFactory.createEmptyBorder(9, 18, 10, 18)));
        JLabel hint = new JLabel("Các trường có dấu * là bắt buộc.");
        hint.setForeground(UIStyle.MUTED);
        footer.add(hint, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = new JButton("Hủy");
        JButton save = new JButton(original == null ? "Lưu hóa chất" : "Lưu thay đổi");
        UIStyle.secondaryButton(cancel);
        UIStyle.primaryButton(save);
        UIStyle.compactButton(cancel, 38);
        UIStyle.compactButton(save, 38);
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> save(save));
        actions.add(cancel);
        actions.add(save);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void save(JButton button) {
        button.setEnabled(false);
        try {
            bus.save(session, new ChemicalDraft(id.getText().trim(), name.getText().trim(),
                    concentration.getText().trim(), unit.getText().trim(), manufacturer.getText().trim(),
                    description.getText().trim(), (String) status.getSelectedItem()), original == null);
            if (saved != null) saved.accept(true);
            dispose();
        } catch (Exception exception) {
            button.setEnabled(true);
            UIStyle.showError(this, exception.getMessage() == null ? "Không thể lưu hóa chất." : exception.getMessage());
        }
    }

    private String safe(String value) { return value == null ? "" : value; }
    private String statusLabel(String value) { return "NgungSuDung".equals(value) ? "Ngừng sử dụng" : "Đang sử dụng"; }
}
