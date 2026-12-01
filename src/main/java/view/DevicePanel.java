package view;

import bus.device.DeviceBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import model.auth.AuthenticatedSession;
import model.device.DeviceModels.Device;
import model.device.DeviceModels.DeviceDraft;
import model.device.DeviceModels.TypeOption;
import view.component.UIStyle;

final class DevicePanel extends JPanel {
    private record StatusOption(String code, String label) {
        @Override public String toString() { return label; }
    }

    private final AuthenticatedSession session;
    private final DeviceBUS bus;
    private final JTextField search = new JTextField();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Mã thiết bị", "Tên thiết bị", "Loại", "Model", "Serial", "Vị trí", "Tình trạng", "__row"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton edit = new JButton("Chỉnh sửa");
    private final JButton status = new JButton("Đổi tình trạng");

    DevicePanel(AuthenticatedSession session, DeviceBUS bus) {
        this.session = session; this.bus = bus;
        setLayout(new BorderLayout(0, 16)); setBackground(MainFrame.PAGE);
        setBorder(BorderFactory.createEmptyBorder(25, 28, 30, 28));
        add(header(), BorderLayout.NORTH); add(body(), BorderLayout.CENTER); load();
    }

    private JPanel header() {
        JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false);
        JPanel labels = new JPanel(); labels.setOpaque(false);
        labels.setLayout(new javax.swing.BoxLayout(labels, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Quản lý thiết bị"); title.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 25)); title.setForeground(MainFrame.TEXT);
        JLabel sub = new JLabel("Theo dõi thiết bị, vị trí, tình trạng và thông tin bảo trì."); sub.setForeground(MainFrame.MUTED);
        labels.add(title); labels.add(javax.swing.Box.createVerticalStrut(5)); labels.add(sub);
        JButton add = new JButton("+ Thêm thiết bị"); UIStyle.primaryButton(add); add.addActionListener(e -> open(null));
        p.add(labels, BorderLayout.WEST); p.add(add, BorderLayout.EAST); return p;
    }

    private JPanel body() {
        JPanel card = new JPanel(new BorderLayout(0, 12)); card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER), BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        JPanel toolbar = new JPanel(new BorderLayout(8, 0)); toolbar.setOpaque(false);
        search.setPreferredSize(new Dimension(380, 36)); UIStyle.field(search); search.putClientProperty("JTextField.placeholderText", "Tìm mã, tên hoặc serial..."); search.addActionListener(e -> load());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0)); actions.setOpaque(false);
        UIStyle.secondaryButton(edit); UIStyle.secondaryButton(status); edit.setEnabled(false); status.setEnabled(false);
        edit.addActionListener(e -> open(selected())); status.addActionListener(e -> changeStatus());
        actions.add(edit); actions.add(status); toolbar.add(search, BorderLayout.CENTER); toolbar.add(actions, BorderLayout.EAST);
        UIStyle.table(table); table.setAutoCreateRowSorter(true); table.setRowHeight(40); table.getColumnModel().getColumn(7).setMinWidth(0); table.getColumnModel().getColumn(7).setMaxWidth(0); table.getColumnModel().getColumn(7).setWidth(0);
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        card.add(toolbar, BorderLayout.NORTH); card.add(new JScrollPane(table), BorderLayout.CENTER); return card;
    }

    private void load() {
        new SwingWorker<List<Device>, Void>() {
            protected List<Device> doInBackground() { return bus.find(session, search.getText()); }
            protected void done() { try { model.setRowCount(0); for (Device d : get()) model.addRow(new Object[]{d.id(),d.name(),d.typeName(),d.model(),d.serial(),d.location(),statusText(d.status()),d}); updateActions(); } catch (Exception e) { UIStyle.showError(DevicePanel.this, message(e)); } }
        }.execute();
    }

    private void open(Device existing) {
        try {
            List<TypeOption> types = bus.types(session);
            JTextField id = field(existing == null ? "" : existing.id()); id.setEditable(existing == null);
            JTextField name = field(existing == null ? "" : existing.name());
            JTextField modelField = field(existing == null ? "" : safe(existing.model()));
            JTextField serial = field(existing == null ? "" : safe(existing.serial()));
            JTextField manufacturer = field(existing == null ? "" : safe(existing.manufacturer()));
            JTextField purchase = field(existing == null || existing.purchaseDate() == null ? "" : existing.purchaseDate().toString());
            JTextField inUse = field(existing == null || existing.inUseDate() == null ? "" : existing.inUseDate().toString());
            JTextField location = field(existing == null ? "" : safe(existing.location()));
            JComboBox<TypeOption> type = new JComboBox<>(types.toArray(TypeOption[]::new)); UIStyle.comboBox(type);
            JComboBox<StatusOption> state = new JComboBox<>(statuses()); UIStyle.comboBox(state);
            if (existing != null) { selectType(type, existing.typeId()); selectStatus(state, existing.status()); }

            JPanel form = new JPanel(new GridBagLayout());
            form.setBackground(Color.WHITE);
            form.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(MainFrame.BORDER),
                    BorderFactory.createEmptyBorder(16, 18, 18, 18)));
            int row = 0;
            row = section(form, row, "Thông tin nhận diện");
            addField(form, row++, "Mã thiết bị", id, true);
            addField(form, row++, "Tên thiết bị", name, true);
            addField(form, row++, "Loại thiết bị", type, true);
            addField(form, row++, "Model", modelField, false);
            addField(form, row++, "Serial", serial, false);
            addField(form, row++, "Hãng sản xuất", manufacturer, false);
            row = section(form, row, "Mua sắm và vận hành");
            addField(form, row++, "Ngày mua", purchase, false, "Định dạng: yyyy-MM-dd");
            addField(form, row++, "Ngày đưa vào sử dụng", inUse, false, "Định dạng: yyyy-MM-dd");
            addField(form, row++, "Vị trí", location, false);
            addField(form, row++, "Tình trạng", state, true);

            Window owner = SwingUtilities.getWindowAncestor(this);
            JDialog dialog = new JDialog(owner, existing == null ? "Thêm thiết bị" : "Chỉnh sửa thiết bị", Dialog.ModalityType.APPLICATION_MODAL);
            JPanel root = new JPanel(new BorderLayout(0, 12));
            root.setBackground(MainFrame.PAGE);
            root.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
            JLabel heading = new JLabel(existing == null ? "Thêm thiết bị mới" : "Cập nhật thông tin thiết bị");
            heading.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 20));
            heading.setForeground(MainFrame.TEXT);
            JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false); top.add(heading, BorderLayout.WEST);
            JScrollPane scroll = new JScrollPane(form);
            scroll.setBorder(null); scroll.getViewport().setBackground(Color.WHITE); scroll.getVerticalScrollBar().setUnitIncrement(14);
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); footer.setOpaque(false);
            JButton cancel = new JButton("Hủy"); UIStyle.secondaryButton(cancel); cancel.addActionListener(e -> dialog.dispose());
            JButton save = new JButton(existing == null ? "Thêm thiết bị" : "Lưu thay đổi"); UIStyle.primaryButton(save);
            save.addActionListener(e -> {
                try {
                    TypeOption selectedType = (TypeOption) type.getSelectedItem();
                    StatusOption selectedStatus = (StatusOption) state.getSelectedItem();
                    if (selectedType == null || selectedStatus == null) throw new IllegalArgumentException("Vui lòng chọn loại thiết bị và tình trạng.");
                    bus.save(session, new DeviceDraft(id.getText().trim(), name.getText().trim(), selectedType.id(), modelField.getText().trim(), serial.getText().trim(), manufacturer.getText().trim(), parseDate(purchase.getText()), parseDate(inUse.getText()), location.getText().trim(), selectedStatus.code()));
                    dialog.dispose(); UIStyle.showSuccess(this, "Đã lưu thông tin thiết bị."); load();
                } catch (Exception ex) { UIStyle.showError(this, message(ex)); }
            });
            footer.add(cancel); footer.add(save);
            root.add(top, BorderLayout.NORTH); root.add(scroll, BorderLayout.CENTER); root.add(footer, BorderLayout.SOUTH);
            dialog.setContentPane(root); dialog.setMinimumSize(new Dimension(650, 520)); dialog.setSize(720, 650); dialog.setLocationRelativeTo(null); dialog.getRootPane().setDefaultButton(save); dialog.setVisible(true);
        } catch (Exception e) { UIStyle.showError(this, message(e)); }
    }

    private static JTextField field(String value) { JTextField field = new JTextField(value); UIStyle.field(field); return field; }

    private static int section(JPanel panel, int row, String title) {
        JLabel label = new JLabel(title); label.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14)); label.setForeground(UIStyle.PRIMARY_DARK);
        GridBagConstraints c = base(row); c.gridx = 0; c.gridwidth = 2; c.insets = new Insets(row == 0 ? 0 : 18, 0, 8, 0); panel.add(label, c); return row + 1;
    }

    private static void addField(JPanel panel, int row, String label, Component component, boolean required) { addField(panel, row, label + (required ? " *" : ""), component, false, null); }
    private static void addField(JPanel panel, int row, String label, Component component, boolean required, String hint) {
        GridBagConstraints lc = base(row); lc.gridx = 0; lc.weightx = 0; lc.fill = GridBagConstraints.NONE; lc.anchor = GridBagConstraints.NORTHWEST; lc.insets = new Insets(5, 0, 5, 18);
        JLabel text = new JLabel(label); text.setForeground(MainFrame.TEXT); panel.add(text, lc);
        JPanel value = new JPanel(new BorderLayout(0, 3)); value.setOpaque(false); value.add(component, BorderLayout.CENTER);
        if (hint != null) { JLabel help = new JLabel(hint); help.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 11)); help.setForeground(MainFrame.MUTED); value.add(help, BorderLayout.SOUTH); }
        GridBagConstraints vc = base(row); vc.gridx = 1; vc.weightx = 1; vc.fill = GridBagConstraints.HORIZONTAL; vc.anchor = GridBagConstraints.NORTHWEST; vc.insets = new Insets(2, 0, 5, 0); panel.add(value, vc);
    }

    private static GridBagConstraints base(int row) { GridBagConstraints c = new GridBagConstraints(); c.gridy = row; c.weighty = 0; return c; }

    private void changeStatus() {
        Device d = selected(); if (d == null) return;
        StatusOption[] values = statuses();
        StatusOption selected = null; for (StatusOption value : values) if (value.code().equals(d.status())) selected = value;
        StatusOption next = (StatusOption) JOptionPane.showInputDialog(this, "Chọn tình trạng mới:", "Cập nhật tình trạng", JOptionPane.PLAIN_MESSAGE, null, values, selected);
        if (next != null) try { bus.updateStatus(session, d.id(), next.code()); load(); } catch (Exception e) { UIStyle.showError(this, message(e)); }
    }

    private Device selected() { int row = table.getSelectedRow(); return row < 0 ? null : (Device) model.getValueAt(table.convertRowIndexToModel(row), 7); }
    private void updateActions() { boolean enabled = selected() != null; edit.setEnabled(enabled); status.setEnabled(enabled); }
    private static void selectType(JComboBox<TypeOption> box, String id) { for (int i=0;i<box.getItemCount();i++) if (id != null && id.equals(box.getItemAt(i).id())) { box.setSelectedIndex(i); return; } }
    private static void selectStatus(JComboBox<StatusOption> box, String code) { for (int i=0;i<box.getItemCount();i++) if (code != null && code.equals(box.getItemAt(i).code())) { box.setSelectedIndex(i); return; } }
    private static StatusOption[] statuses() { return new StatusOption[]{new StatusOption("Tot", "Tốt"), new StatusOption("DangSuDung", "Đang sử dụng"), new StatusOption("CanBaoTri", "Cần bảo trì"), new StatusOption("DangSuaChua", "Đang sửa chữa"), new StatusOption("NgungSuDung", "Ngừng sử dụng"), new StatusOption("ThanhLy", "Thanh lý")}; }
    private static LocalDate parseDate(String value) { return value == null || value.isBlank() ? null : LocalDate.parse(value.trim()); }
    private static String safe(String value) { return value == null ? "" : value; }
    private static String statusText(String value) { return switch (value == null ? "" : value) { case "Tot" -> "Tốt"; case "DangSuDung" -> "Đang sử dụng"; case "CanBaoTri" -> "Cần bảo trì"; case "DangSuaChua" -> "Đang sửa chữa"; case "NgungSuDung" -> "Ngừng sử dụng"; case "ThanhLy" -> "Thanh lý"; default -> value; }; }
    private static String message(Exception e) { Throwable c=e.getCause()==null?e:e.getCause(); return c.getMessage()==null?"Không thể thực hiện thao tác.":c.getMessage(); }
}
