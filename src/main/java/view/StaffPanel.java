package view;

import bus.staff.StaffBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import model.auth.AuthenticatedSession;
import model.staff.StaffModels.Staff;
import view.component.UIStyle;

final class StaffPanel extends JPanel {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final AuthenticatedSession session;
    private final StaffBUS bus;
    private final boolean doctors;
    private final JTextField search = new JTextField();
    private final DefaultTableModel model;
    private final JTable table;
    private final JPanel detail = new JPanel(new BorderLayout());
    private final JButton edit = new JButton("Chỉnh sửa");
    private Staff hovered;
    private final java.util.Map<String, String> specialtyNames = new java.util.HashMap<>();

    StaffPanel(AuthenticatedSession session, StaffBUS bus, boolean doctors) {
        this.session = session;
        this.bus = bus;
        this.doctors = doctors;
        model = new DefaultTableModel(new Object[]{
            "Mã NV", "Họ tên", "Bộ phận", "Chức danh", "Chuyên khoa", "Trạng thái", "__row"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        setLayout(new BorderLayout(0, 14));
        setBackground(MainFrame.PAGE);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 26, 26));
        add(header(), BorderLayout.NORTH);
        add(body(), BorderLayout.CENTER);
        edit.addActionListener(e -> {
            Staff selected = selected();
            if (selected != null) open(selected);
        });
        load();
    }

    private JPanel header() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setOpaque(false);
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(doctors ? "Quản lý bác sĩ" : "Quản lý nhân viên");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(MainFrame.TEXT);
        JLabel subtitle = new JLabel("Tra cứu hồ sơ, thông tin công việc và chuyên môn.");
        subtitle.setForeground(MainFrame.MUTED);
        labels.add(title);
        labels.add(Box.createVerticalStrut(4));
        labels.add(subtitle);
        JButton add = new JButton(doctors ? "+ Thêm bác sĩ" : "+ Thêm nhân viên");
        UIStyle.primaryButton(add);
        UIStyle.compactButton(add, 36);
        add.setVisible(session.hasPermission("NHANSU_SUA"));
        add.addActionListener(e -> {
            new StaffDialog(SwingUtilities.getWindowAncestor(this), session, bus, null, doctors).setVisible(true);
            load();
        });
        panel.add(labels, BorderLayout.WEST);
        panel.add(add, BorderLayout.EAST);
        return panel;
    }

    private JPanel body() {
        JPanel outer = new JPanel(new BorderLayout(14, 0));
        outer.setOpaque(false);
        JPanel list = new JPanel(new BorderLayout(0, 10));
        list.setBackground(Color.WHITE);
        list.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        search.setPreferredSize(new Dimension(360, 36));
        search.putClientProperty("JTextField.placeholderText", "Tìm mã, họ tên, số điện thoại...");
        UIStyle.field(search);
        list.add(search, BorderLayout.NORTH);
        configureTable();
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        list.add(tableScroll, BorderLayout.CENTER);
        search.addActionListener(e -> load());
        outer.add(list, BorderLayout.CENTER);
        outer.add(detailCard(), BorderLayout.EAST);
        return outer;
    }

    private void configureTable() {
        UIStyle.table(table);
        table.setRowHeight(38);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        int[] widths = {78, 170, 145, 145, 150, 120, 0};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(6).setMinWidth(0);
        table.getColumnModel().getColumn(6).setMaxWidth(0);
        table.getColumnModel().getColumn(6).setWidth(0);
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                if (row >= 0) showDetail((Staff) table.getValueAt(table.convertRowIndexToModel(row), 6));
            }
        });
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                showDetail((Staff) table.getValueAt(table.convertRowIndexToModel(table.getSelectedRow()), 6));
            }
        });
    }

    private JPanel detailCard() {
        detail.setPreferredSize(new Dimension(350, 0));
        detail.setMinimumSize(new Dimension(300, 0));
        detail.setBackground(Color.WHITE);
        detail.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        showEmptyDetail();
        return detail;
    }

    private void showEmptyDetail() {
        detail.removeAll();
        detail.add(detailHeader(null), BorderLayout.NORTH);
        JLabel hint = new JLabel("Chọn một nhân viên để xem chi tiết", SwingConstants.CENTER);
        hint.setForeground(MainFrame.MUTED);
        detail.add(hint, BorderLayout.CENTER);
        detail.add(detailFooter(), BorderLayout.SOUTH);
        detail.revalidate();
        detail.repaint();
    }

    private JPanel detailHeader(Staff staff) {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(MainFrame.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        AvatarView avatar = new AvatarView(staff, 54);
        header.add(avatar, BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(staff == null ? "Hồ sơ nhân sự" : safe(staff.name()));
        name.setFont(new Font("Segoe UI", Font.BOLD, 15));
        name.setForeground(Color.WHITE);
        JLabel id = new JLabel(staff == null ? "Chọn một dòng để xem chi tiết"
                : safe(staff.id()) + " · " + safe(staff.titleName()));
        id.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        id.setForeground(new Color(0xCBD5E1));
        text.add(name);
        text.add(Box.createVerticalStrut(4));
        text.add(id);
        if (staff != null) {
            JLabel status = new JLabel(statusText(staff.status()));
            status.setOpaque(true);
            status.setBackground(statusColor(staff.status()));
            status.setForeground(Color.WHITE);
            status.setFont(new Font("Segoe UI", Font.BOLD, 11));
            status.setBorder(BorderFactory.createEmptyBorder(3, 7, 3, 7));
            status.setAlignmentX(LEFT_ALIGNMENT);
            text.add(Box.createVerticalStrut(6));
            text.add(status);
        }
        header.add(text, BorderLayout.CENTER);
        return header;
    }

    private JPanel detailFooter() {
        JPanel footer = new JPanel(new GridLayout(1, 2, 8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));
        JButton refresh = new JButton("Làm mới");
        UIStyle.secondaryButton(refresh);
        UIStyle.compactButton(refresh, 36);
        UIStyle.primaryButton(edit);
        UIStyle.compactButton(edit, 36);
        edit.setEnabled(session.hasPermission("NHANSU_SUA") && hovered != null);
        refresh.addActionListener(e -> load());
        footer.add(refresh);
        footer.add(edit);
        return footer;
    }

    private void showDetail(Staff staff) {
        if (staff == null || staff == hovered) return;
        hovered = staff;
        detail.removeAll();
        detail.add(detailHeader(staff), BorderLayout.NORTH);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(12, 14, 8, 14));
        body.add(infoSection("Thông tin liên hệ", new String[]{
            "Giới tính", safe(staff.gender()), "Ngày sinh", format(staff.birth()),
            "Điện thoại", safe(staff.phone()), "Email", safe(staff.email()), "Địa chỉ", safe(staff.address())}));
        body.add(Box.createVerticalStrut(10));
        body.add(infoSection("Thông tin công việc", new String[]{
            "Bộ phận", safe(staff.departmentName()), "Chức danh", safe(staff.titleName()),
            "Ngày bắt đầu", format(staff.startDate())}));
        if (staff.doctor()) {
            body.add(Box.createVerticalStrut(10));
            body.add(infoSection("Thông tin chuyên môn", new String[]{
                "Học vị", safe(staff.degree()), "Chuyên môn", safe(staff.specialty()),
                "Chuyên khoa", safe(staff.specialtyName()), "Chứng chỉ", safe(staff.license())}));
        }
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        detail.add(scroll, BorderLayout.CENTER);
        detail.add(detailFooter(), BorderLayout.SOUTH);
        detail.revalidate();
        detail.repaint();
    }

    private JPanel infoSection(String title, String[] values) {
        JPanel section = new JPanel(new BorderLayout(0, 6));
        section.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(MainFrame.TEXT);
        section.add(heading, BorderLayout.NORTH);
        JPanel rows = new JPanel(new GridBagLayout());
        rows.setOpaque(false);
        for (int i = 0; i < values.length; i += 2) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = i / 2;
            labelConstraints.anchor = GridBagConstraints.NORTHWEST;
            labelConstraints.fill = GridBagConstraints.HORIZONTAL;
            labelConstraints.weightx = 0;
            labelConstraints.insets = new Insets(4, 0, 4, 10);
            JLabel label = new JLabel(values[i]);
            label.setForeground(MainFrame.MUTED);
            rows.add(label, labelConstraints);
            GridBagConstraints valueConstraints = new GridBagConstraints();
            valueConstraints.gridx = 1;
            valueConstraints.gridy = i / 2;
            valueConstraints.weightx = 1;
            valueConstraints.fill = GridBagConstraints.HORIZONTAL;
            valueConstraints.anchor = GridBagConstraints.NORTHWEST;
            valueConstraints.insets = new Insets(4, 0, 4, 0);
            JLabel value = new JLabel(html(values[i + 1]));
            value.setForeground(MainFrame.TEXT);
            rows.add(value, valueConstraints);
        }
        section.add(rows, BorderLayout.CENTER);
        JPanel separator = new JPanel();
        separator.setPreferredSize(new Dimension(1, 1));
        separator.setBackground(MainFrame.BORDER);
        section.add(separator, BorderLayout.SOUTH);
        return section;
    }

    private void load() {
        new SwingWorker<java.util.List<Staff>, Void>() {
            @Override protected java.util.List<Staff> doInBackground() {
                java.util.List<Staff> result = bus.find(session, search.getText(), doctors);
                specialtyNames.clear();
                for (model.staff.StaffModels.Option option : bus.specialties(session)) {
                    specialtyNames.put(option.id(), option.name());
                }
                return result;
            }
            @Override protected void done() {
                try {
                    model.setRowCount(0);
                    for (Staff staff : get()) {
                        model.addRow(new Object[]{staff.id(), staff.name(), staff.departmentName(),
                            staff.titleName(), doctors ? staff.specialty() : "—", statusText(staff.status()), staff});
                    }
                    for (int row = 0; row < model.getRowCount(); row++) {
                        Staff staff = (Staff) model.getValueAt(row, 6);
                        model.setValueAt(doctors ? specialtyNames.getOrDefault(staff.specialtyId(), staff.specialtyName()) : "—", row, 4);
                    }
                    hovered = null;
                    showEmptyDetail();
                } catch (Exception e) {
                    UIStyle.showError(StaffPanel.this, e.getCause() == null ? e.getMessage() : e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private Staff selected() {
        int row = table.getSelectedRow();
        return row < 0 ? hovered : (Staff) table.getValueAt(table.convertRowIndexToModel(row), 6);
    }

    private void open(Staff staff) {
        new StaffDialog(SwingUtilities.getWindowAncestor(this), session, bus, staff, doctors).setVisible(true);
        load();
    }

    private static String html(String value) {
        return "<html><div style='width:180px'>" + value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;") + "</div></html>";
    }

    private static String format(LocalDate value) { return value == null ? "Chưa cập nhật" : DATE.format(value); }
    private static String safe(Object value) { return value == null || value.toString().isBlank() ? "Chưa cập nhật" : value.toString(); }

    private static String statusText(String value) {
        return switch (value == null ? "" : value) {
            case "DangLam" -> "Đang làm việc";
            case "ThuViec" -> "Thử việc";
            case "TamNghi" -> "Tạm nghỉ";
            case "DaNghi" -> "Đã nghỉ";
            default -> value == null || value.isBlank() ? "Chưa xác định" : value;
        };
    }

    private static Color statusColor(String value) {
        return switch (value == null ? "" : value) {
            case "DangLam" -> new Color(0x159570);
            case "DaNghi" -> new Color(0x64748B);
            default -> new Color(0xC58A25);
        };
    }

    private static final class AvatarView extends JPanel {
        private final Staff staff;
        private final int size;
        AvatarView(Staff staff, int size) {
            this.staff = staff;
            this.size = size;
            setOpaque(false);
            setPreferredSize(new Dimension(size, size));
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0xD9F7F2));
            g.fillRoundRect(0, 0, size, size, 18, 18);
            String path = staff == null ? null : staff.avatarPath();
            if (path != null && !path.isBlank() && new File(path).isFile()) {
                Image image = new javax.swing.ImageIcon(path).getImage();
                g.clip(new RoundRectangle2D.Double(0, 0, size, size, 18, 18));
                g.drawImage(image, 0, 0, size, size, this);
            } else {
                g.setColor(UIStyle.PRIMARY_DARK);
                g.setFont(new Font("Segoe UI", Font.BOLD, 18));
                String initials = initials(staff == null ? "NV" : staff.name());
                int width = g.getFontMetrics().stringWidth(initials);
                g.drawString(initials, (size - width) / 2, (size + g.getFontMetrics().getAscent()) / 2 - 2);
            }
            g.dispose();
        }
        private static String initials(String value) {
            String[] words = value == null ? new String[0] : value.trim().split("\\s+");
            if (words.length == 0) return "NV";
            if (words.length == 1) return new String(Character.toChars(words[0].codePointAt(0))).toUpperCase(Locale.forLanguageTag("vi-VN"));
            int first = words[0].codePointAt(0);
            int last = words[words.length - 1].codePointAt(0);
            return (new String(Character.toChars(first)) + new String(Character.toChars(last)))
                    .toUpperCase(Locale.forLanguageTag("vi-VN"));
        }
    }
}
