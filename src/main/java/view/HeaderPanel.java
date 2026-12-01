package view;

import bus.admin.AdminCrudBUS;
import java.time.Duration;
import java.time.LocalDateTime;
import model.auth.AuthenticatedSession;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import model.admin.AdminCrudModels.Notification;
import view.component.AppIcon;
import view.component.UIStyle;

final class HeaderPanel extends JPanel {
    private final JLabel pageTitle = new JLabel("Tổng quan");
    private final JLabel notificationBadge = new JLabel("0", SwingConstants.CENTER);
    private final Consumer<String> onNavigate;
    private final AuthenticatedSession session;
    private final AdminCrudBUS notificationBus = new AdminCrudBUS();

    HeaderPanel(AuthenticatedSession session, List<String> pages,
            Consumer<String> onNavigate, Runnable onLogout,
            Runnable onChangePassword, Runnable onToggleSidebar) {
        super(new BorderLayout(0, 8));
        this.session = session;
        this.onNavigate = onNavigate;
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, MainFrame.BORDER),
                new EmptyBorder(10, 22, 8, 22)));
        setPreferredSize(new Dimension(0, 72));

        JButton sidebarToggle = iconButton("menu", "Thu gọn / mở rộng thanh điều hướng", 18);
        sidebarToggle.addActionListener(event -> onToggleSidebar.run());

        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        pageTitle.setForeground(MainFrame.TEXT);
        JPanel titleArea = new JPanel(new BorderLayout(14, 0));
        titleArea.setOpaque(false);
        titleArea.add(sidebarToggle, BorderLayout.WEST);
        titleArea.add(pageTitle, BorderLayout.CENTER);

        JTextField search = new JTextField();
        UIStyle.field(search);
        search.putClientProperty("JTextField.placeholderText", "Tìm nhanh chức năng...");
        search.setPreferredSize(new Dimension(280, 36));
        search.setMinimumSize(new Dimension(180, 36));
        search.addActionListener(event -> searchPage(search, pages, onNavigate));
        JButton searchButton = iconButton("search", "Tìm kiếm chức năng", 18);
        searchButton.addActionListener(event -> searchPage(search, pages, onNavigate));
        JPanel searchGroup = new JPanel(new BorderLayout(5, 0));
        searchGroup.setOpaque(false);
        searchGroup.add(search, BorderLayout.CENTER);
        searchGroup.add(searchButton, BorderLayout.EAST);

        JButton notifications = iconButton("bell", "Thông báo", 18);
        notifications.addActionListener(this::showNotifications);
        notificationBadge.setFont(new Font("Segoe UI", Font.BOLD, 9));
        notificationBadge.setForeground(Color.WHITE);
        notificationBadge.setBackground(new Color(0xDC2626));
        notificationBadge.setOpaque(true);
        notificationBadge.setBorder(new EmptyBorder(1, 4, 1, 4));
        notificationBadge.setPreferredSize(new Dimension(17, 15));
        notificationBadge.setMinimumSize(new Dimension(17, 15));
        notificationBadge.setMaximumSize(new Dimension(25, 15));
        notificationBadge.putClientProperty("FlatLaf.style", "arc: 999; borderWidth: 0");
        notificationBadge.setVisible(false);
        JPanel notificationGroup = new JPanel(null);
        notificationGroup.setOpaque(false);
        notificationGroup.setPreferredSize(new Dimension(35, 30));
        notificationGroup.setMinimumSize(new Dimension(35, 30));
        notificationGroup.setMaximumSize(new Dimension(35, 30));
        notifications.setBounds(3, 3, 29, 24);
        notificationBadge.setBounds(20, 0, 17, 15);
        notificationGroup.add(notifications);
        notificationGroup.add(notificationBadge);

        JButton account = new JButton(session.getEmployeeName(), new AppIcon("user", MainFrame.BLUE, 17));
        account.setToolTipText(session.getDisplayRole());
        account.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        account.setForeground(MainFrame.TEXT);
        account.setBackground(Color.WHITE);
        account.setBorder(new EmptyBorder(6, 6, 6, 4));
        account.setIconTextGap(8);
        account.setFocusPainted(false);
        account.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        account.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(7, 10, 7, 10)));
        account.putClientProperty("JButton.buttonType", "roundRect");
        account.putClientProperty("FlatLaf.style", "focusWidth: 0; hoverBackground: #F1F8F8");
        account.addActionListener(event -> showAccountMenu(
                account, session, onLogout, onChangePassword));

        JPanel actions = new JPanel(new BorderLayout(14, 0));
        actions.setOpaque(false);
        JPanel right = new JPanel(new BorderLayout(12, 0));
        right.setOpaque(false);
        if (session.hasPermission("TAIKHOAN_QUANLY")) {
            right.add(notificationGroup, BorderLayout.WEST);
        }
        right.add(account, BorderLayout.EAST);
        actions.add(searchGroup, BorderLayout.WEST);
        actions.add(right, BorderLayout.EAST);

        JPanel topRow = new JPanel(new BorderLayout(18, 0));
        topRow.setOpaque(false);
        topRow.add(titleArea, BorderLayout.WEST);
        topRow.add(actions, BorderLayout.EAST);

        add(topRow, BorderLayout.CENTER);
        if (session.hasPermission("TAIKHOAN_QUANLY")) {
            loadNotificationBadge();
        }
    }

    void setPageTitle(String title) {
        pageTitle.setText(title);
    }

    private void searchPage(JTextField search, List<String> pages, Consumer<String> onNavigate) {
        String query = search.getText().trim().toLowerCase();
        if (query.isEmpty()) {
            return;
        }
        for (String page : pages) {
            if (page.toLowerCase().contains(query)) {
                onNavigate.accept(page);
                search.setText("");
                return;
            }
        }
        JOptionPane.showMessageDialog(this, "Không tìm thấy chức năng phù hợp.",
                "Tìm kiếm", JOptionPane.INFORMATION_MESSAGE);
    }

    private void loadNotificationBadge() {
        new SwingWorker<List<Notification>, Void>() {
            @Override
            protected List<Notification> doInBackground() {
                return notificationBus.notifications(session, "");
            }

            @Override
            protected void done() {
                try {
                    List<Notification> notifications = get();
                    long unreadCount = notifications.stream()
                            .filter(item -> !"DaDoc".equals(item.status()))
                            .count();
                    updateNotificationBadge(unreadCount);
                } catch (Exception exception) {
                    notificationBadge.setVisible(false);
                }
            }
        }.execute();
    }

    private void updateNotificationBadge(long unreadCount) {
        notificationBadge.setText(unreadCount > 99 ? "99+" : String.valueOf(unreadCount));
        notificationBadge.setVisible(unreadCount > 0);
    }

    private void showNotifications(ActionEvent event) {
        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(0, 0, 0, 0)));
        popup.setLightWeightPopupEnabled(true);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.setPreferredSize(new Dimension(390, 390));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(new Color(0xF4F8FB));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, MainFrame.BORDER),
                new EmptyBorder(14, 16, 12, 16)));
        JLabel title = new JLabel("Thông báo gần đây");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(MainFrame.TEXT);
        JLabel unread = new JLabel("Đang tải...", SwingConstants.CENTER);
        unread.setFont(new Font("Segoe UI", Font.BOLD, 11));
        unread.setForeground(Color.WHITE);
        unread.setOpaque(true);
        unread.setBackground(MainFrame.TEAL);
        unread.setBorder(new EmptyBorder(4, 9, 4, 9));
        header.add(title, BorderLayout.WEST);
        header.add(unread, BorderLayout.EAST);

        JPanel list = new JPanel();
        list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
        list.setBackground(Color.WHITE);
        list.setBorder(new EmptyBorder(6, 8, 6, 8));
        JLabel loading = new JLabel("Đang tải thông báo...", SwingConstants.CENTER);
        loading.setForeground(MainFrame.MUTED);
        list.add(loading);
        list.add(Box.createVerticalGlue());
        JScrollPane notificationScroll = new JScrollPane(list);
        notificationScroll.setBorder(null);
        notificationScroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        notificationScroll.getVerticalScrollBar().setUnitIncrement(12);

        root.add(header, BorderLayout.NORTH);
        root.add(notificationScroll, BorderLayout.CENTER);
        popup.add(root);
        JButton anchor = (JButton) event.getSource();
        popup.show(anchor, Math.min(0, anchor.getWidth() - 390), anchor.getHeight());

        new SwingWorker<List<Notification>, Void>() {
            @Override
            protected List<Notification> doInBackground() {
                return notificationBus.notifications(session, "");
            }

            @Override
            protected void done() {
                try {
                    List<Notification> notifications = get();
                    long unreadCount = notifications.stream().filter(item -> !"DaDoc".equals(item.status())).count();
                    unread.setText(unreadCount + " mới");
                    updateNotificationBadge(unreadCount);
                    list.removeAll();
                    if (notifications.isEmpty()) {
                        JLabel empty = new JLabel("Chưa có thông báo mới", SwingConstants.CENTER);
                        empty.setForeground(MainFrame.MUTED);
                        empty.setBorder(new EmptyBorder(30, 10, 30, 10));
                        list.add(empty);
                    } else {
                        for (Notification item : notifications) {
                            list.add(notificationItem(iconFor(item.type()), item.title(),
                                    notificationMeta(item), !"DaDoc".equals(item.status())));
                        }
                    }
                    list.add(Box.createVerticalGlue());
                    list.revalidate();
                    list.repaint();
                } catch (Exception exception) {
                    unread.setText("!");
                    notificationBadge.setText("!");
                    notificationBadge.setVisible(true);
                    list.removeAll();
                    JLabel error = new JLabel("Không thể tải thông báo", SwingConstants.CENTER);
                    error.setForeground(UIStyle.DANGER);
                    error.setBorder(new EmptyBorder(30, 10, 30, 10));
                    list.add(error);
                    list.revalidate();
                    list.repaint();
                }
            }
        }.execute();
    }

    private void showAccountMenu(
            JButton anchor,
            AuthenticatedSession session,
            Runnable onLogout,
            Runnable onChangePassword) {
        JPopupMenu menu = new JPopupMenu();
        javax.swing.JMenuItem accountInfo = new javax.swing.JMenuItem(
                "Thông tin tài khoản", new AppIcon("user", MainFrame.BLUE, 16));
        accountInfo.addActionListener(event -> JOptionPane.showMessageDialog(
                this,
                "Nhân viên: " + session.getEmployeeName()
                        + "\nTên đăng nhập: " + session.getUsername()
                        + "\nVai trò: " + session.getDisplayRole(),
                "Thông tin tài khoản",
                JOptionPane.INFORMATION_MESSAGE));
        menu.add(accountInfo);
        javax.swing.JMenuItem changePassword = new javax.swing.JMenuItem(
                "Đổi mật khẩu", new AppIcon("key", MainFrame.MUTED, 16));
        changePassword.addActionListener(event -> onChangePassword.run());
        menu.add(changePassword);
        menu.addSeparator();
        javax.swing.JMenuItem logout = new javax.swing.JMenuItem(
                "Đăng xuất", new AppIcon("logout", UIStyle.DANGER, 16));
        logout.setForeground(UIStyle.DANGER);
        logout.setBackground(new Color(0xFDE7EA));
        logout.setOpaque(true);
        logout.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        logout.addActionListener(event -> onLogout.run());
        menu.add(logout);
        menu.show(anchor, 0, anchor.getHeight());
    }

    private JPanel notificationItem(String icon, String text, String meta, boolean unread) {
        JPanel item = new JPanel(new BorderLayout(10, 0));
        item.setAlignmentX(LEFT_ALIGNMENT);
        item.setBackground(unread ? new Color(0xF0FBFA) : Color.WHITE);
        item.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xE8EEF2)),
                new EmptyBorder(10, 8, 10, 8)));
        JLabel iconLabel = new JLabel(new AppIcon(icon, MainFrame.TEAL, 18));
        iconLabel.setPreferredSize(new Dimension(25, 25));
        JLabel dot = new JLabel("●");
        dot.setForeground(unread ? MainFrame.TEAL : new Color(0xC9D2D9));
        dot.setFont(new Font("Segoe UI", Font.BOLD, 10));
        JPanel textBlock = new JPanel();
        textBlock.setOpaque(false);
        textBlock.setLayout(new javax.swing.BoxLayout(textBlock, javax.swing.BoxLayout.Y_AXIS));
        JLabel message = new JLabel("<html><div style='width:285px'>" + text + "</div></html>");
        message.setFont(new Font("Segoe UI", unread ? Font.BOLD : Font.PLAIN, 12));
        message.setForeground(MainFrame.TEXT);
        JLabel details = new JLabel(meta);
        details.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        details.setForeground(MainFrame.MUTED);
        textBlock.add(message);
        textBlock.add(Box.createVerticalStrut(4));
        textBlock.add(details);
        item.add(iconLabel, BorderLayout.WEST);
        item.add(textBlock, BorderLayout.CENTER);
        item.add(dot, BorderLayout.EAST);
        return item;
    }

    private static String iconFor(String type) {
        return switch (type == null ? "" : type) {
            case "LichHen" -> "calendar";
            case "Kho" -> "equipment";
            case "ThanhToan" -> "billing";
            case "ChamSoc" -> "medical";
            default -> "bell";
        };
    }

    private static String notificationMeta(Notification notification) {
        String type = switch (notification.type() == null ? "" : notification.type()) {
            case "LichHen" -> "Lịch hẹn";
            case "NhacViec" -> "Nhắc việc";
            case "Kho" -> "Kho";
            case "ThanhToan" -> "Thanh toán";
            case "ChamSoc" -> "Chăm sóc";
            default -> "Hệ thống";
        };
        String time = notification.sentAt() == null ? "Chưa xác định thời gian" : relativeTime(notification.sentAt());
        return type + " · " + time + (notification.channel() == null || notification.channel().isBlank() ? "" : " · " + notification.channel());
    }

    private static String relativeTime(LocalDateTime sentAt) {
        long minutes = Math.max(0, Duration.between(sentAt, LocalDateTime.now()).toMinutes());
        if (minutes < 1) return "Vừa xong";
        if (minutes < 60) return minutes + " phút trước";
        long hours = minutes / 60;
        if (hours < 24) return hours + " giờ trước";
        long days = hours / 24;
        return days + " ngày trước";
    }

    private JButton iconButton(String icon, String tooltip, int size) {
        JButton button = new JButton(new AppIcon(icon, MainFrame.MUTED, size));
        button.setToolTipText(tooltip);
        button.setForeground(MainFrame.MUTED);
        button.setBackground(Color.WHITE);
        button.setBorder(new EmptyBorder(5, 8, 5, 8));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setHorizontalAlignment(SwingConstants.CENTER);
        return button;
    }
}
