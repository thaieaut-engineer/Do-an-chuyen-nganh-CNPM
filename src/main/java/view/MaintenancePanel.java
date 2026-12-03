package view;

import bus.device.MaintenanceBUS;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.auth.AuthenticatedSession;
import model.device.MaintenanceModels.*;
import view.component.UIStyle;
import view.component.MoneyFormat;

final class MaintenancePanel extends JPanel {
    private final AuthenticatedSession session;
    private final MaintenanceBUS bus = new MaintenanceBUS();
    private final boolean schedule;
    private final JTextField search = new JTextField();
    private final DefaultTableModel model = new DefaultTableModel();
    private final JTable table = new JTable(model);
    private final JButton edit = new JButton("Chỉnh sửa");
    private final JButton cancel = new JButton("Hủy");

    MaintenancePanel(AuthenticatedSession session, boolean schedule) {
        this.session = session; this.schedule = schedule;
        setLayout(new BorderLayout(0, 12)); setBackground(MainFrame.PAGE);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        add(header(), BorderLayout.NORTH); add(body(), BorderLayout.CENTER); load();
    }

    private JPanel header() {
        JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false);
        JLabel title = new JLabel(schedule ? "Lịch bảo dưỡng thiết bị" : "Phiếu sửa chữa thiết bị");
        title.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 20)); title.setForeground(MainFrame.TEXT);
        JButton add = new JButton("+ Thêm mới"); UIStyle.primaryButton(add); add.addActionListener(e -> open(null));
        p.add(title, BorderLayout.WEST); p.add(add, BorderLayout.EAST); return p;
    }

    private JPanel body() {
        JPanel p = new JPanel(new BorderLayout(0, 10)); p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER), BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        search.setPreferredSize(new Dimension(360, 34)); UIStyle.field(search); search.putClientProperty("JTextField.placeholderText", "Tìm mã thiết bị hoặc nội dung..."); search.addActionListener(e -> load());
        JButton refresh = new JButton("Làm mới"); UIStyle.secondaryButton(refresh); refresh.addActionListener(e -> load());
        UIStyle.secondaryButton(edit); UIStyle.dangerButton(cancel); edit.setEnabled(false); cancel.setEnabled(false);
        edit.addActionListener(e -> open(selected())); cancel.addActionListener(e -> remove());
        table.getSelectionModel().addListSelectionListener(e -> { boolean on = selected() != null; edit.setEnabled(on); cancel.setEnabled(on); });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0)); actions.setOpaque(false); actions.add(edit); actions.add(cancel); actions.add(refresh);
        JPanel top = new JPanel(new BorderLayout(8, 0)); top.setOpaque(false); top.add(search, BorderLayout.CENTER); top.add(actions, BorderLayout.EAST);
        UIStyle.table(table); table.setAutoCreateRowSorter(true); p.add(top, BorderLayout.NORTH); p.add(new JScrollPane(table), BorderLayout.CENTER); return p;
    }

    private void load() {
        new SwingWorker<List<?>, Void>() {
            protected List<?> doInBackground() { return schedule ? bus.schedules(session, search.getText()) : bus.repairs(session, search.getText()); }
            protected void done() {
                try { List<?> rows = get(); if (schedule) setSchedules(rows); else setRepairs(rows); }
                catch (Exception e) { UIStyle.showError(MaintenancePanel.this, message(e)); }
            }
        }.execute();
    }

    private void setSchedules(List<?> rows) {
        model.setDataVector(new Object[0][8], new Object[]{"Mã", "Thiết bị", "Ngày dự kiến", "Ngày thực hiện", "Nội dung", "Nhân viên", "Trạng thái", "__row"});
        for (Object o : rows) { Schedule x = (Schedule) o; model.addRow(new Object[]{x.id(), x.deviceId()+" - "+x.deviceName(), x.expectedDate(), x.completedDate(), x.content(), x.employeeId(), x.status(), x}); }
        hideRowColumn();
    }

    private void setRepairs(List<?> rows) {
        model.setDataVector(new Object[0][8], new Object[]{"Mã", "Thiết bị", "Ngày báo", "Mô tả sự cố", "Ngày sửa", "Nhân viên", "Trạng thái", "__row"});
        for (Object o : rows) { Repair x = (Repair) o; model.addRow(new Object[]{x.id(), x.deviceId()+" - "+x.deviceName(), x.reportedDate(), x.description(), x.repairedDate(), x.employeeId(), x.status(), x}); }
        hideRowColumn();
    }

    private void hideRowColumn() { table.getColumnModel().getColumn(7).setMinWidth(0); table.getColumnModel().getColumn(7).setMaxWidth(0); table.getColumnModel().getColumn(7).setWidth(0); }

    private void open(Object old) {
        try {
            JTextField device = field(old == null ? "" : schedule ? ((Schedule) old).deviceId() : ((Repair) old).deviceId());
            JTextField date = field(old == null ? LocalDate.now().toString() : schedule ? String.valueOf(((Schedule) old).expectedDate()) : String.valueOf(((Repair) old).repairedDate()));
            JTextField completed = field(old == null ? "" : schedule ? String.valueOf(((Schedule) old).completedDate() == null ? "" : ((Schedule) old).completedDate()) : "");
            JTextField description = field(old == null ? "" : schedule ? safe(((Schedule) old).content()) : safe(((Repair) old).description()));
            JTextField vendor = field(old == null ? "" : schedule ? safe(((Schedule) old).vendor()) : safe(((Repair) old).vendor()));
            JTextField employee = field(old == null ? "" : schedule ? safe(((Schedule) old).employeeId()) : safe(((Repair) old).employeeId()));
            JTextField cost = field(old == null ? "" : money(schedule ? ((Schedule) old).cost() : ((Repair) old).cost()));
            JTextField note = field(old == null ? "" : schedule ? "" : safe(((Repair) old).note()));
            JComboBox<StatusOption> state = new JComboBox<>(statuses(schedule)); UIStyle.comboBox(state);
            if (old != null) selectStatus(state, schedule ? ((Schedule) old).status() : ((Repair) old).status());
            UIStyle.field(device); UIStyle.field(date); UIStyle.field(completed); UIStyle.field(description); UIStyle.field(vendor); UIStyle.field(employee); UIStyle.field(cost); UIStyle.field(note);

            JPanel form = new JPanel(new GridBagLayout()); form.setBackground(Color.WHITE);
            form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER), BorderFactory.createEmptyBorder(16, 18, 18, 18)));
            int row = 0;
            row = section(form, row, schedule ? "Thông tin lịch bảo dưỡng" : "Thông tin phiếu sửa chữa");
            addField(form, row++, "Mã thiết bị *", device, null);
            addField(form, row++, schedule ? "Ngày dự kiến *" : "Ngày sửa", date, "Định dạng: yyyy-MM-dd");
            if (schedule) addField(form, row++, "Ngày thực hiện", completed, "Có thể để trống nếu chưa hoàn tất");
            addField(form, row++, schedule ? "Nội dung *" : "Mô tả sự cố *", description, null);
            addField(form, row++, "Đơn vị thực hiện", vendor, null);
            addField(form, row++, schedule ? "Nhân viên phụ trách" : "Nhân viên tiếp nhận", employee, null);
            addField(form, row++, "Chi phí", cost, "Nhập số tiền, ví dụ: 1800000");
            if (!schedule) addField(form, row++, "Ghi chú", note, null);
            addField(form, row++, "Trạng thái *", state, null);

            Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
            JDialog dialog = new JDialog(owner, schedule ? "Lịch bảo dưỡng" : "Phiếu sửa chữa", Dialog.ModalityType.APPLICATION_MODAL);
            JPanel root = new JPanel(new BorderLayout(0, 12)); root.setBackground(MainFrame.PAGE); root.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
            JLabel heading = new JLabel(old == null ? (schedule ? "Tạo lịch bảo dưỡng" : "Tạo phiếu sửa chữa") : (schedule ? "Cập nhật lịch bảo dưỡng" : "Cập nhật phiếu sửa chữa"));
            heading.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 20)); heading.setForeground(MainFrame.TEXT);
            JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false); top.add(heading, BorderLayout.WEST);
            JScrollPane scroll = new JScrollPane(form); scroll.setBorder(null); scroll.getViewport().setBackground(Color.WHITE); scroll.getVerticalScrollBar().setUnitIncrement(14);
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); footer.setOpaque(false);
            JButton close = new JButton("Hủy"); UIStyle.secondaryButton(close); close.addActionListener(e -> dialog.dispose());
            JButton save = new JButton(old == null ? (schedule ? "Tạo lịch" : "Tạo phiếu") : "Lưu thay đổi"); UIStyle.primaryButton(save);
            save.addActionListener(e -> {
                try {
                    Long id = old == null ? null : schedule ? ((Schedule) old).id() : ((Repair) old).id();
                    BigDecimal amount = cost.getText().isBlank() ? null : new BigDecimal(cost.getText().trim());
                    StatusOption selected = (StatusOption) state.getSelectedItem(); if (selected == null) throw new IllegalArgumentException("Vui lòng chọn trạng thái.");
                    if (schedule) bus.save(session, new ScheduleDraft(id, device.getText().trim(), LocalDate.parse(date.getText().trim()), parseDate(completed.getText()), description.getText().trim(), vendor.getText().trim(), employee.getText().trim(), amount, selected.code()));
                    else bus.save(session, new RepairDraft(id, device.getText().trim(), description.getText().trim(), parseDate(date.getText()), vendor.getText().trim(), amount, selected.code(), employee.getText().trim(), note.getText().trim()));
                    dialog.dispose(); UIStyle.showSuccess(this, "Đã lưu thông tin bảo dưỡng."); load();
                } catch (Exception ex) { UIStyle.showError(this, message(ex)); }
            });
            footer.add(close); footer.add(save); root.add(top, BorderLayout.NORTH); root.add(scroll, BorderLayout.CENTER); root.add(footer, BorderLayout.SOUTH);
            dialog.setContentPane(root); dialog.setMinimumSize(new Dimension(620, 520)); dialog.setSize(700, 650); dialog.setLocationRelativeTo(null); dialog.getRootPane().setDefaultButton(save); dialog.setVisible(true);
        } catch (Exception e) { UIStyle.showError(this, message(e)); }
    }

    private record StatusOption(String code, String label) { @Override public String toString() { return label; } }
    private static StatusOption[] statuses(boolean schedule) {
        return schedule
                ? new StatusOption[]{new StatusOption("LenLich", "Lên lịch"), new StatusOption("DaThucHien", "Đã thực hiện"), new StatusOption("QuaHan", "Quá hạn"), new StatusOption("Huy", "Đã hủy")}
                : new StatusOption[]{new StatusOption("MoiBao", "Mới báo"), new StatusOption("DangXuLy", "Đang xử lý"), new StatusOption("DaSua", "Đã sửa"), new StatusOption("KhongTheSua", "Không thể sửa"), new StatusOption("Huy", "Đã hủy")};
    }
    private static void selectStatus(JComboBox<StatusOption> box, String code) { for (int i = 0; i < box.getItemCount(); i++) if (box.getItemAt(i).code().equals(code)) { box.setSelectedIndex(i); return; } }
    private static int section(JPanel panel, int row, String title) { JLabel label = new JLabel(title); label.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14)); label.setForeground(UIStyle.PRIMARY_DARK); GridBagConstraints c = base(row); c.gridx = 0; c.gridwidth = 2; c.insets = new Insets(row == 0 ? 0 : 18, 0, 8, 0); panel.add(label, c); return row + 1; }
    private static void addField(JPanel panel, int row, String label, Component component, String hint) {
        GridBagConstraints lc = base(row); lc.gridx = 0; lc.weightx = 0; lc.fill = GridBagConstraints.NONE; lc.anchor = GridBagConstraints.NORTHWEST; lc.insets = new Insets(5, 0, 5, 18); panel.add(new JLabel(label), lc);
        JPanel value = new JPanel(new BorderLayout(0, 3)); value.setOpaque(false); value.add(component, BorderLayout.CENTER); if (hint != null) { JLabel help = new JLabel(hint); help.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 11)); help.setForeground(MainFrame.MUTED); value.add(help, BorderLayout.SOUTH); }
        GridBagConstraints vc = base(row); vc.gridx = 1; vc.weightx = 1; vc.fill = GridBagConstraints.HORIZONTAL; vc.insets = new Insets(2, 0, 5, 0); panel.add(value, vc);
    }
    private static GridBagConstraints base(int row) { GridBagConstraints c = new GridBagConstraints(); c.gridy = row; return c; }

    private Object selected() { int r = table.getSelectedRow(); return r < 0 ? null : model.getValueAt(table.convertRowIndexToModel(r), 7); }
    private void remove() { Object old = selected(); if (old == null || JOptionPane.showConfirmDialog(this, "Chuyển bản ghi sang trạng thái Hủy?", "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return; try { bus.delete(session, schedule ? ((Schedule) old).id() : ((Repair) old).id(), schedule); load(); } catch (Exception e) { UIStyle.showError(this, message(e)); } }
    private static JTextField field(String value) { JTextField f = new JTextField(value == null || "null".equals(value) ? "" : value); UIStyle.field(f); return f; }
    private static LocalDate parseDate(String value) { return value == null || value.isBlank() ? null : LocalDate.parse(value.trim()); }
    private static String money(BigDecimal value) { return MoneyFormat.input(value); }
    private static String safe(String value) { return value == null ? "" : value; }
    private static String message(Exception e) { Throwable c = e.getCause() == null ? e : e.getCause(); return c.getMessage() == null ? "Không thể thực hiện thao tác." : c.getMessage(); }
}
