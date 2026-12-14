package view;

import bus.serviceorder.ServiceOrderBUS;
import bus.serviceorder.ServiceOrderException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import model.auth.AuthenticatedSession;
import model.serviceorder.ServiceCatalogDraft;
import model.serviceorder.ServiceCatalogItem;
import view.component.UIStyle;

final class ServiceCatalogDialog extends JDialog {
    private final AuthenticatedSession session;
    private final ServiceOrderBUS serviceOrderBUS;
    private final Runnable onSaved;
    private final ServiceCatalogItem editingItem;
    private final JTextField codeField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JTextField typeField = new JTextField();
    private final JTextField unitField = new JTextField();
    private final JTextField priceField = new JTextField();
    private final JTextArea descriptionArea = new JTextArea(3, 30);
    private final JComboBox<StatusOption> statusCombo = new JComboBox<>(new StatusOption[]{
        new StatusOption("Đang áp dụng", "DangApDung"),
        new StatusOption("Ngừng áp dụng", "NgungApDung")
    });
    private final JLabel message = new JLabel(" ");
    private final JButton saveButton = new JButton("Thêm dịch vụ");
    private boolean saving;

    ServiceCatalogDialog(java.awt.Window owner, AuthenticatedSession session,
            ServiceOrderBUS serviceOrderBUS, Runnable onSaved) {
        this(owner, session, serviceOrderBUS, null, onSaved);
    }

    ServiceCatalogDialog(java.awt.Window owner, AuthenticatedSession session,
            ServiceOrderBUS serviceOrderBUS, ServiceCatalogItem editingItem,
            Runnable onSaved) {
        super(owner, editingItem == null ? "Thêm dịch vụ" : "Chỉnh sửa dịch vụ",
                ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.serviceOrderBUS = serviceOrderBUS;
        this.editingItem = editingItem;
        this.onSaved = onSaved;
        saveButton.setText(editingItem == null ? "Thêm dịch vụ" : "Lưu thay đổi");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        if (editingItem != null) {
            codeField.setText(editingItem.maDichVu());
            codeField.setEditable(false);
            nameField.setText(editingItem.tenDichVu());
            typeField.setText(editingItem.loaiDichVu() == null ? "" : editingItem.loaiDichVu());
            unitField.setText(editingItem.donViTinh() == null ? "" : editingItem.donViTinh());
            priceField.setText(editingItem.giaHienHanh() == null
                    ? "" : editingItem.giaHienHanh().toPlainString());
            descriptionArea.setText(editingItem.moTa() == null ? "" : editingItem.moTa());
            statusCombo.setSelectedIndex(editingItem.dangApDung() ? 0 : 1);
        }
        setMinimumSize(new Dimension(560, 430));
        setSize(680, 540);
        setLocationRelativeTo(owner);
        getRootPane().setDefaultButton(saveButton);
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.PAGE);
        root.add(header(), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(16, 18, 12, 18));
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 10));
        fields.setOpaque(false);
        fields.add(field("Mã dịch vụ *", codeField));
        fields.add(field("Tên dịch vụ *", nameField));
        fields.add(field("Loại dịch vụ", typeField));
        fields.add(field("Đơn vị tính", unitField));
        fields.add(field("Giá hiện hành (VNĐ) *", priceField));
        fields.add(field("Trạng thái", statusCombo));
        codeField.putClientProperty("JTextField.placeholderText", "Ví dụ: DV-XQUANG");
        nameField.putClientProperty("JTextField.placeholderText", "Nhập tên dịch vụ...");
        typeField.putClientProperty("JTextField.placeholderText", "Ví dụ: Chẩn đoán hình ảnh");
        unitField.putClientProperty("JTextField.placeholderText", "Ví dụ: Lần");
        priceField.putClientProperty("JTextField.placeholderText", "Ví dụ: 250000");
        JPanel informationCard = card("01. THÔNG TIN DỊCH VỤ", fields);
        GridBagConstraints informationConstraints = new GridBagConstraints();
        informationConstraints.gridx = 0;
        informationConstraints.gridy = 0;
        informationConstraints.weightx = 1;
        informationConstraints.weighty = 0;
        informationConstraints.fill = GridBagConstraints.HORIZONTAL;
        informationConstraints.anchor = GridBagConstraints.NORTH;
        informationConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        form.add(informationCard, informationConstraints);

        JPanel description = new JPanel(new BorderLayout(0, 6));
        description.setOpaque(false);
        JLabel label = new JLabel("Mô tả");
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        label.setForeground(UIStyle.TEXT);
        UIStyle.textArea(descriptionArea);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.putClientProperty("JTextArea.placeholderText",
                "Nhập mô tả dịch vụ (không bắt buộc)...");
        JScrollPane scroll = new JScrollPane(descriptionArea);
        scroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        scroll.setMinimumSize(new Dimension(0, 80));
        scroll.setPreferredSize(new Dimension(0, 100));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        description.add(label, BorderLayout.NORTH);
        description.add(scroll, BorderLayout.CENTER);
        JPanel descriptionCard = card("02. MÔ TẢ DỊCH VỤ", description);
        descriptionCard.setMinimumSize(new Dimension(0, 132));
        descriptionCard.setPreferredSize(new Dimension(0, 144));
        descriptionCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        GridBagConstraints descriptionConstraints = new GridBagConstraints();
        descriptionConstraints.gridx = 0;
        descriptionConstraints.gridy = 1;
        descriptionConstraints.weightx = 1;
        descriptionConstraints.weighty = 1;
        descriptionConstraints.fill = GridBagConstraints.BOTH;
        descriptionConstraints.anchor = GridBagConstraints.NORTH;
        form.add(descriptionCard, descriptionConstraints);

        JScrollPane bodyScroll = new JScrollPane(form,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        bodyScroll.setBorder(null);
        bodyScroll.getViewport().setBackground(UIStyle.PAGE);
        bodyScroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        root.add(bodyScroll, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.NAVY);
        header.setBorder(new EmptyBorder(12, 18, 10, 18));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new javax.swing.BoxLayout(labels, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel(editingItem == null ? "Thêm dịch vụ" : "Chỉnh sửa dịch vụ");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel(editingItem == null
                ? "Thêm dịch vụ mới vào danh mục dùng cho chỉ định"
                : "Cập nhật thông tin dịch vụ trong danh mục");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(205, 218, 232));
        labels.add(title);
        labels.add(javax.swing.Box.createVerticalStrut(4));
        labels.add(subtitle);
        header.add(labels, BorderLayout.CENTER);
        return header;
    }

    private JPanel card(String title, java.awt.Component content) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(12, 14, 12, 14)));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(UIStyle.PRIMARY_DARK);
        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel field(String title, java.awt.Component component) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(UIStyle.TEXT);
        panel.add(label, BorderLayout.NORTH);
        if (component instanceof JTextField textField) {
            UIStyle.field(textField);
            UIStyle.compactComponent(textField, UIStyle.CONTROL_HEIGHT);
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
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UIStyle.BORDER),
                new EmptyBorder(10, 18, 12, 18)));
        message.setForeground(UIStyle.MUTED);
        footer.add(message, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = new JButton("Hủy");
        UIStyle.secondaryButton(cancel);
        cancel.setForeground(UIStyle.TEXT);
        cancel.setBackground(Color.WHITE);
        cancel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(7, 12, 7, 12)));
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

    private void save() {
        if (saving) return;
        BigDecimal price;
        try {
            price = parsePrice();
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
            return;
        }
        ServiceCatalogDraft draft = new ServiceCatalogDraft(
                codeField.getText().trim(), nameField.getText().trim(),
                typeField.getText().trim(), unitField.getText().trim(),
                descriptionArea.getText().trim(),
                ((StatusOption) statusCombo.getSelectedItem()).value(), price);
        saving = true;
        saveButton.setEnabled(false);
        message.setForeground(UIStyle.MUTED);
        message.setText("Đang lưu dịch vụ...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws ServiceOrderException {
                if (editingItem == null) {
                    serviceOrderBUS.createService(session, draft);
                } else {
                    serviceOrderBUS.updateService(session, draft);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    if (onSaved != null) onSaved.run();
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Lưu dịch vụ bị gián đoạn.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    showError(cause == null ? "Không thể lưu dịch vụ." : cause.getMessage());
                } finally {
                    saving = false;
                    saveButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private void showError(String text) {
        message.setForeground(UIStyle.DANGER);
        message.setText(text == null || text.isBlank() ? "Không thể lưu dịch vụ." : text);
    }

    private BigDecimal parsePrice() {
        String raw = priceField.getText().trim().replace(" ", "");
        if (raw.isEmpty()) {
            return null;
        }
        try {
            // Accept both 250000 and Vietnamese-style 250.000,50 input.
            return new BigDecimal(raw.replace(".", "").replace(",", "."));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Giá dịch vụ phải là số hợp lệ.", exception);
        }
    }

    private record StatusOption(String label, String value) {
        @Override
        public String toString() {
            return label;
        }
    }
}
