package view;

import bus.warehouse.WarehouseBUS;
import bus.warehouse.WarehouseException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import model.auth.AuthenticatedSession;
import model.warehouse.WarehouseModels.Medicine;
import model.warehouse.WarehouseModels.MedicineDraft;
import view.component.UIStyle;

final class MedicineDialog extends JDialog {
    private static final Logger LOGGER = Logger.getLogger(MedicineDialog.class.getName());
    private final AuthenticatedSession session;
    private final WarehouseBUS warehouseBUS;
    private final Medicine existing;
    private final Runnable onSaved;
    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JTextField ingredientField = new JTextField();
    private final JTextField strengthField = new JTextField();
    private final JTextField formField = new JTextField();
    private final JTextField unitField = new JTextField();
    private final JTextField routeField = new JTextField();
    private final JTextField manufacturerField = new JTextField();
    private final JTextField countryField = new JTextField();
    private final JTextArea descriptionField = new JTextArea();
    private final JComboBox<Choice> statusCombo = new JComboBox<>();
    private final JButton saveButton = new JButton();
    private final JLabel message = new JLabel(" ");

    MedicineDialog(java.awt.Window owner, AuthenticatedSession session,
            WarehouseBUS warehouseBUS, Medicine existing, Runnable onSaved) {
        super(owner, existing == null ? "Thêm thuốc" : "Chỉnh sửa thuốc", ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.warehouseBUS = warehouseBUS;
        this.existing = existing;
        this.onSaved = onSaved;
        saveButton.setText(existing == null ? "Thêm thuốc" : "Lưu thay đổi");
        statusCombo.addItem(new Choice("DangSuDung", "Đang sử dụng"));
        statusCombo.addItem(new Choice("NgungSuDung", "Ngừng sử dụng"));
        if (existing != null) populate(existing);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(620, 560));
        setSize(Math.min(820, Math.max(620, screen.width - 80)),
                Math.min(720, Math.max(560, screen.height - 80)));
        setLocationRelativeTo(owner);
        getRootPane().setDefaultButton(saveButton);
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(16, 18, 14, 18));
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(card("01. THÔNG TIN THUỐC", medicineFields()));
        form.add(Box.createVerticalStrut(10));
        form.add(card("02. THÔNG TIN NHÀ SẢN XUẤT", manufacturerFields()));
        form.add(Box.createVerticalStrut(10));
        form.add(card("03. MÔ TẢ THUỐC", descriptionField()));
        JScrollPane body = new JScrollPane(form, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        body.setBorder(null);
        body.getViewport().setBackground(UIStyle.PAGE);
        body.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        root.add(body, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.NAVY);
        header.setBorder(new EmptyBorder(12, 18, 10, 18));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(existing == null ? "Thêm thuốc" : "Chỉnh sửa thuốc");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel(existing == null
                ? "Thêm thuốc mới vào danh mục và quản lý tồn kho"
                : "Cập nhật thông tin thuốc trong danh mục");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(205, 218, 232));
        labels.add(title);
        labels.add(Box.createVerticalStrut(4));
        labels.add(subtitle);
        header.add(labels, BorderLayout.CENTER);
        return header;
    }

    private JPanel medicineFields() {
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 10));
        fields.setOpaque(false);
        fields.add(field("Mã thuốc *", idField, "Ví dụ: THUOC-PAR-500"));
        fields.add(field("Tên thuốc *", nameField, "Nhập tên thuốc..."));
        fields.add(field("Hoạt chất", ingredientField, "Ví dụ: Paracetamol"));
        fields.add(field("Hàm lượng", strengthField, "Ví dụ: 500 mg"));
        fields.add(field("Dạng bào chế", formField, "Ví dụ: Viên nén"));
        fields.add(field("Đơn vị tính", unitField, "Ví dụ: Viên, chai, hộp"));
        fields.add(field("Đường dùng mặc định", routeField, "Ví dụ: Uống"));
        fields.add(field("Trạng thái", statusCombo, null));
        idField.setEditable(existing == null);
        return fields;
    }

    private JPanel manufacturerFields() {
        JPanel fields = new JPanel(new GridLayout(1, 2, 12, 10));
        fields.setOpaque(false);
        fields.add(field("Hãng sản xuất", manufacturerField, "Nhập tên hãng sản xuất..."));
        fields.add(field("Nước sản xuất", countryField, "Nhập quốc gia sản xuất..."));
        return fields;
    }

    private JPanel descriptionField() {
        JPanel content = new JPanel(new BorderLayout(0, 5));
        content.setOpaque(false);
        descriptionField.setLineWrap(true);
        descriptionField.setWrapStyleWord(true);
        descriptionField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        descriptionField.putClientProperty("JTextArea.placeholderText", "Nhập mô tả thuốc (không bắt buộc)...");
        UIStyle.textArea(descriptionField);
        JScrollPane scroll = new JScrollPane(descriptionField);
        scroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        scroll.setMinimumSize(new Dimension(0, 80));
        scroll.setPreferredSize(new Dimension(0, 100));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        JLabel label = new JLabel("Mô tả");
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(UIStyle.TEXT);
        content.add(label, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        return content;
    }

    private JPanel card(String title, java.awt.Component content) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(12, 14, 12, 14)));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(UIStyle.PRIMARY_DARK);
        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel field(String title, java.awt.Component component, String placeholder) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(UIStyle.TEXT);
        panel.add(label, BorderLayout.NORTH);
        if (component instanceof JTextField textField) {
            UIStyle.field(textField);
            UIStyle.compactComponent(textField, UIStyle.CONTROL_HEIGHT);
            if (placeholder != null) textField.putClientProperty("JTextField.placeholderText", placeholder);
        } else if (component instanceof JComboBox<?> comboBox) {
            UIStyle.comboBox(comboBox);
            UIStyle.compactComponent(comboBox, UIStyle.CONTROL_HEIGHT);
        }
        panel.add(component, BorderLayout.CENTER);
        return panel;
    }

    private JPanel footer() {
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIStyle.BORDER),
                new EmptyBorder(9, 18, 10, 18)));
        message.setForeground(UIStyle.MUTED);
        footer.add(message, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = new JButton("Hủy");
        UIStyle.secondaryButton(cancel);
        UIStyle.compactButton(cancel);
        UIStyle.primaryButton(saveButton);
        UIStyle.compactButton(saveButton);
        cancel.addActionListener(event -> dispose());
        saveButton.addActionListener(event -> save());
        actions.add(cancel);
        actions.add(saveButton);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void populate(Medicine medicine) {
        idField.setText(medicine.id());
        nameField.setText(medicine.name());
        ingredientField.setText(medicine.activeIngredient());
        strengthField.setText(medicine.strength());
        formField.setText(medicine.dosageForm());
        unitField.setText(medicine.unit());
        routeField.setText(medicine.defaultRoute());
        manufacturerField.setText(medicine.manufacturer());
        countryField.setText(medicine.country());
        descriptionField.setText(medicine.description());
        for (int i = 0; i < statusCombo.getItemCount(); i++) {
            if (statusCombo.getItemAt(i).code().equals(medicine.status())) {
                statusCombo.setSelectedIndex(i);
                break;
            }
        }
    }

    private void save() {
        Choice status = (Choice) statusCombo.getSelectedItem();
        MedicineDraft draft = new MedicineDraft(idField.getText().trim(), nameField.getText().trim(),
                ingredientField.getText().trim(), strengthField.getText().trim(), formField.getText().trim(),
                unitField.getText().trim(), routeField.getText().trim(), manufacturerField.getText().trim(),
                countryField.getText().trim(), descriptionField.getText().trim(), status == null ? "" : status.code());
        saveButton.setEnabled(false);
        message.setForeground(UIStyle.MUTED);
        message.setText("Đang lưu thuốc...");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws WarehouseException {
                warehouseBUS.saveMedicine(session, draft, existing == null);
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    onSaved.run();
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError(exception);
                } catch (ExecutionException exception) {
                    showError(exception.getCause());
                } finally {
                    saveButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private void showError(Throwable error) {
        LOGGER.log(Level.SEVERE, "Không thể lưu thuốc.", error);
        String text = error == null || error.getMessage() == null ? "Lỗi không xác định." : error.getMessage();
        message.setForeground(new Color(0xB42318));
        message.setText(text);
        JOptionPane.showMessageDialog(this, text, "Không thể lưu thuốc", JOptionPane.ERROR_MESSAGE);
    }

    private record Choice(String code, String label) {
        @Override public String toString() { return label; }
    }
}
