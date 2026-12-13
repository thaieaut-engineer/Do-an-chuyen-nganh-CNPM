package view;

import bus.account.AccountBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import model.account.AccountModels.AccountRow;
import model.auth.AuthenticatedSession;
import view.component.UIStyle;

final class AccountPanel extends JPanel {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final AuthenticatedSession session;
    private final AccountBUS bus;
    private final JTextField search = new JTextField();
    private final JComboBox<String> filter = new JComboBox<>(new String[]{
        "Tất cả trạng thái", "HoatDong", "Khoa", "ChoKichHoat", "ThuHoi"});
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{
        "ID", "Tên đăng nhập", "Nhân viên", "Vai trò", "Trạng thái", "Đăng nhập gần nhất", "__row"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JPanel detail = new JPanel(new BorderLayout());
    private final JButton edit = new JButton("Chỉnh sửa");
    private final JButton toggle = new JButton();
    private AccountRow hovered;

    AccountPanel(AuthenticatedSession session, AccountBUS bus) {
        this.session = session;
        this.bus = bus;
        setLayout(new BorderLayout(0, 14));
        setBackground(MainFrame.PAGE);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 26, 26));
        add(heading(), BorderLayout.NORTH);
        add(card(), BorderLayout.CENTER);
        edit.addActionListener(e -> { if (hovered != null) open(hovered); });
        toggle.addActionListener(e -> toggle());
        load();
    }

    void refreshData() { load(); }

    private JPanel heading() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setOpaque(false);
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Quản lý tài khoản");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(MainFrame.TEXT);
        JLabel subtitle = new JLabel("Quản lý tài khoản đăng nhập và phân quyền người dùng.");
        subtitle.setForeground(MainFrame.MUTED);
        labels.add(title);
        labels.add(Box.createVerticalStrut(4));
        labels.add(subtitle);
        JButton add = new JButton("+ Tạo tài khoản");
        UIStyle.primaryButton(add);
        UIStyle.compactButton(add, 36);
        add.addActionListener(e -> {
            new AccountDialog(SwingUtilities.getWindowAncestor(this), session, bus, null).setVisible(true);
            load();
        });
        panel.add(labels, BorderLayout.WEST);
        panel.add(add, BorderLayout.EAST);
        return panel;
    }

    private JPanel card() {
        JPanel outer = new JPanel(new BorderLayout(14, 0));
        outer.setOpaque(false);
        JPanel list = new JPanel(new BorderLayout(0, 10));
        list.setBackground(Color.WHITE);
        list.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        search.setPreferredSize(new Dimension(300, 36));
        search.putClientProperty("JTextField.placeholderText", "Tìm tên đăng nhập, nhân viên...");
        UIStyle.field(search);
        UIStyle.comboBox(filter);
        filter.setPreferredSize(new Dimension(170, 36));
        bar.add(search, BorderLayout.CENTER);
        bar.add(filter, BorderLayout.EAST);
        list.add(bar, BorderLayout.NORTH);
        configureTable();
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        list.add(tableScroll, BorderLayout.CENTER);
        search.addActionListener(e -> load());
        filter.addActionListener(e -> load());
        outer.add(list, BorderLayout.CENTER);
        outer.add(detailCard(), BorderLayout.EAST);
        return outer;
    }

    private void configureTable() {
        UIStyle.table(table);
        table.setRowHeight(38);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        int[] widths = {54, 150, 190, 150, 120, 150, 0};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.getColumnModel().getColumn(6).setMinWidth(0);
        table.getColumnModel().getColumn(6).setMaxWidth(0);
        table.getColumnModel().getColumn(6).setWidth(0);
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                if (row >= 0) showDetail((AccountRow) table.getValueAt(table.convertRowIndexToModel(row), 6));
            }
        });
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                showDetail((AccountRow) table.getValueAt(table.convertRowIndexToModel(table.getSelectedRow()), 6));
            }
        });
    }

    private JPanel detailCard() {
        detail.setMinimumSize(new Dimension(300, 0));
        detail.setPreferredSize(new Dimension(350, 0));
        detail.setBackground(Color.WHITE);
        detail.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        showEmpty();
        return detail;
    }

    private void showEmpty() {
        detail.removeAll();
        detail.add(detailHeader(null), BorderLayout.NORTH);
        JLabel hint = new JLabel("Chọn một tài khoản để xem chi tiết", SwingConstants.CENTER);
        hint.setForeground(MainFrame.MUTED);
        detail.add(hint, BorderLayout.CENTER);
        detail.add(detailFooter(), BorderLayout.SOUTH);
        detail.revalidate();
        detail.repaint();
    }

    private JPanel detailHeader(AccountRow row) {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(MainFrame.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(new AccountAvatar(48), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel username = new JLabel(row == null ? "Tài khoản" : safe(row.username()));
        username.setFont(new Font("Segoe UI", Font.BOLD, 15));
        username.setForeground(Color.WHITE);
        JLabel employee = new JLabel(row == null ? "Chọn một dòng để xem chi tiết"
                : safe(row.employeeName()) + " · " + safe(row.employeeId()));
        employee.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        employee.setForeground(new Color(0xCBD5E1));
        text.add(username);
        text.add(Box.createVerticalStrut(3));
        text.add(employee);
        if (row != null) {
            JLabel status = new JLabel(statusText(row.status()));
            status.setOpaque(true);
            status.setBackground(statusColor(row.status()));
            status.setForeground(Color.WHITE);
            status.setFont(new Font("Segoe UI", Font.BOLD, 10));
            status.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            status.setAlignmentX(LEFT_ALIGNMENT);
            text.add(Box.createVerticalStrut(4));
            text.add(status);
        }
        header.add(text, BorderLayout.CENTER);
        return header;
    }

    private JPanel detailFooter() {
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, MainFrame.BORDER),
                BorderFactory.createEmptyBorder(10, 12, 12, 12)));
        JPanel primary = new JPanel(new GridLayout(1, 2, 8, 0));
        primary.setOpaque(false);
        JButton refresh = new JButton("Làm mới");
        UIStyle.secondaryButton(refresh);
        UIStyle.primaryButton(edit);
        UIStyle.compactButton(refresh, 36);
        UIStyle.compactButton(edit, 36);
        edit.setEnabled(hovered != null);
        refresh.addActionListener(e -> load());
        primary.add(refresh);
        primary.add(edit);
        footer.add(primary, BorderLayout.NORTH);
        UIStyle.compactButton(toggle, 36);
        toggle.setText(hovered != null && "HoatDong".equals(hovered.status()) ? "Khóa tài khoản" : "Mở khóa tài khoản");
        if (hovered != null && "HoatDong".equals(hovered.status())) UIStyle.dangerButton(toggle);
        else UIStyle.successButton(toggle);
        toggle.setEnabled(hovered != null && !"ThuHoi".equals(hovered.status()));
        footer.add(toggle, BorderLayout.SOUTH);
        return footer;
    }

    private void showDetail(AccountRow row) {
        if (row == null || row == hovered) return;
        hovered = row;
        detail.removeAll();
        detail.add(detailHeader(row), BorderLayout.NORTH);
        JPanel body = new JPanel();
        body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createEmptyBorder(10, 14, 8, 14));
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(accountSection("Thông tin tài khoản", new String[]{
            "Tên đăng nhập", safe(row.username()), "Mã nhân viên", safe(row.employeeId()),
            "Họ tên nhân viên", safe(row.employeeName()), "Vai trò", safe(row.roles()),
            "Ngày tạo tài khoản", format(row.createdAt()), "Đăng nhập gần nhất", formatLastLogin(row.lastLoginAt())}));
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        detail.add(scroll, BorderLayout.CENTER);
        detail.add(detailFooter(), BorderLayout.SOUTH);
        detail.revalidate();
        detail.repaint();
    }

    private JPanel accountSection(String title, String[] values) {
        JPanel section = new JPanel(new BorderLayout(0, 5));
        section.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(MainFrame.TEXT);
        section.add(heading, BorderLayout.NORTH);
        JPanel rows = new JPanel(new GridBagLayout());
        rows.setOpaque(false);
        for (int i = 0; i < values.length; i += 2) {
            GridBagConstraints keyConstraints = new GridBagConstraints();
            keyConstraints.gridx = 0; keyConstraints.gridy = i / 2;
            keyConstraints.anchor = GridBagConstraints.NORTHWEST;
            keyConstraints.insets = new Insets(4, 0, 4, 10);
            JLabel key = new JLabel(values[i]);
            key.setForeground(MainFrame.MUTED);
            rows.add(key, keyConstraints);
            GridBagConstraints valueConstraints = new GridBagConstraints();
            valueConstraints.gridx = 1; valueConstraints.gridy = i / 2;
            valueConstraints.weightx = 1; valueConstraints.fill = GridBagConstraints.HORIZONTAL;
            valueConstraints.anchor = GridBagConstraints.NORTHWEST;
            valueConstraints.insets = new Insets(4, 0, 4, 0);
            JLabel value = new JLabel("<html><div style='width:175px'>" + escape(values[i + 1]) + "</div></html>");
            value.setForeground(MainFrame.TEXT);
            rows.add(value, valueConstraints);
        }
        section.add(rows, BorderLayout.CENTER);
        JPanel separator = new JPanel();
        separator.setBackground(MainFrame.BORDER);
        separator.setPreferredSize(new Dimension(1, 1));
        section.add(separator, BorderLayout.SOUTH);
        return section;
    }

    private void toggle() {
        if (hovered == null) return;
        String next = "HoatDong".equals(hovered.status()) ? "Khoa" : "HoatDong";
        String action = "HoatDong".equals(next) ? "Mở khóa" : "Khóa";
        if (JOptionPane.showConfirmDialog(this, action + " tài khoản '" + hovered.username() + "'?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            bus.changeStatus(session, hovered.id(), next);
            UIStyle.showSuccess(this, "Đã cập nhật trạng thái tài khoản.");
            load();
        } catch (RuntimeException e) { UIStyle.showError(this, e.getMessage()); }
    }

    private void open(AccountRow row) {
        new AccountDialog(SwingUtilities.getWindowAncestor(this), session, bus, row).setVisible(true);
        load();
    }

    private void load() {
        new SwingWorker<java.util.List<AccountRow>, Void>() {
            @Override protected java.util.List<AccountRow> doInBackground() {
                String status = filter.getSelectedIndex() == 0 ? "" : (String) filter.getSelectedItem();
                return bus.search(session, search.getText(), status);
            }
            @Override protected void done() {
                try {
                    model.setRowCount(0);
                    for (AccountRow row : get()) model.addRow(new Object[]{row.id(), row.username(),
                        row.employeeId() + " - " + row.employeeName(), row.roles(), statusText(row.status()),
                        formatLastLogin(row.lastLoginAt()), row});
                    hovered = null;
                    showEmpty();
                } catch (Exception e) {
                    UIStyle.showError(AccountPanel.this, e.getCause() == null ? e.getMessage() : e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private static String format(LocalDateTime value) { return value == null ? "Chưa cập nhật" : DATE_TIME.format(value); }
    private static String formatLastLogin(LocalDateTime value) { return value == null ? "Chưa đăng nhập" : DATE_TIME.format(value); }
    private static String safe(Object value) { return value == null || value.toString().isBlank() ? "Chưa cập nhật" : value.toString(); }
    private static String escape(String value) { return safe(value).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    private static String statusText(String value) {
        return switch (value == null ? "" : value) {
            case "HoatDong" -> "Hoạt động";
            case "Khoa" -> "Đã khóa";
            case "ChoKichHoat" -> "Chờ kích hoạt";
            case "ThuHoi" -> "Đã thu hồi";
            default -> value == null || value.isBlank() ? "Chưa xác định" : value;
        };
    }
    private static Color statusColor(String value) {
        return switch (value == null ? "" : value) {
            case "HoatDong" -> new Color(0x159570);
            case "Khoa", "ThuHoi" -> new Color(0xC44756);
            default -> new Color(0xC58A25);
        };
    }

    private static final class AccountAvatar extends JPanel {
        private final int size;
        AccountAvatar(int size) { this.size = size; setOpaque(false); setPreferredSize(new Dimension(size, size)); }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0xD9F7F2));
            g.fillOval(0, 0, size, size);
            g.setColor(UIStyle.PRIMARY_DARK);
            g.fillOval(size / 3, size / 5, size / 3, size / 3);
            g.fillRoundRect(size / 5, size / 2, size * 3 / 5, size * 2 / 5, 12, 12);
            g.dispose();
        }
    }
}
