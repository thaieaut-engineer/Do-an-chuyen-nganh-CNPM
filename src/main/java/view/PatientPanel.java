package view;

import bus.patient.BenhNhanBUS;
import bus.patient.PatientException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Insets;
import java.awt.print.PrinterException;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import model.auth.AuthenticatedSession;
import model.patient.BenhNhan;
import model.patient.PatientFilter;
import model.patient.PatientPage;
import model.report.ReportDocument;
import service.export.ExcelExportService;
import service.export.ExportException;
import service.export.ExportPermissionService;
import service.export.PdfExportService;
import service.export.PrintService;
import view.component.AppIcon;
import view.component.UIStyle;

final class PatientPanel extends JPanel {
    private static final Logger LOGGER = Logger.getLogger(PatientPanel.class.getName());
    private static final int PAGE_SIZE = 10;
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AuthenticatedSession session;
    private final BenhNhanBUS patientBUS;
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> genderFilter =
            new JComboBox<>(new String[]{"Tất cả giới tính", "Nam", "Nữ", "Khác"});
    private final JComboBox<StatusFilter> statusFilter =
            new JComboBox<>(new StatusFilter[]{
                new StatusFilter("Tất cả trạng thái", ""),
                new StatusFilter("Đang hoạt động", "HoatDong"),
                new StatusFilter("Tạm khóa", "TamKhoa")
            });
    private final JLabel resultCount = new JLabel(" ");
    private final JLabel listTitle = new JLabel("Danh sách bệnh nhân");
    private final JLabel pageLabel = new JLabel("Trang 1 / 1");
    private final JLabel message = new JLabel(" ");
    private final JPanel patientDetail = new JPanel(new BorderLayout());
    private BenhNhan hoveredPatient;
    private final JButton clearSearchButton = new JButton("Xóa");
    private final JButton previousButton = new JButton("Trước");
    private final JButton nextButton = new JButton("Sau");
    private final JButton refreshButton = new JButton("Làm mới");
    private final JButton addButton = new JButton("+ Thêm bệnh nhân");
    private final JButton detailsButton = new JButton("Xem chi tiết");
    private final JButton editButton = new JButton("Chỉnh sửa");
    private final JButton statusButton = new JButton("Tạm khóa");
    private final JButton exportExcelButton = new JButton("Excel");
    private final JButton exportPdfButton = new JButton("PDF");
    private final JButton printButton = new JButton("In");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Mã bệnh nhân", "Họ tên", "Ngày sinh", "Giới tính",
                "Số điện thoại", "Trạng thái"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final Timer searchTimer;

    private int currentPage;
    private int totalPages = 1;
    private boolean loading;
    private boolean reloadAfterLoad;

    PatientPanel(
            AuthenticatedSession session,
            BenhNhanBUS patientBUS) {
        if (session == null || !session.isActive()) {
            throw new IllegalArgumentException("Không thể mở danh sách bệnh nhân khi chưa đăng nhập.");
        }
        this.session = session;
        this.patientBUS = patientBUS;
        tableModel.addColumn("__row");
        this.searchTimer = new Timer(350, event -> {
            currentPage = 0;
            loadPatients();
        });
        searchTimer.setRepeats(false);

        setLayout(new BorderLayout());
        setBackground(MainFrame.PAGE);
        setBorder(new EmptyBorder(18, 22, 18, 22));
        configureListActions();
        add(createContent(), BorderLayout.CENTER);
        loadPatients();
    }

    void refreshData() {
        loadPatients();
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        JPanel heading = createHeading();
        heading.setBorder(new EmptyBorder(0, 0, 8, 0));
        content.add(heading, BorderLayout.NORTH);
        content.add(createListCard(), BorderLayout.CENTER);
        return content;
    }

    private void configureListActions() {
        UIStyle.secondaryButton(refreshButton);
        refreshButton.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        standardizeButtonHeight(refreshButton);
        refreshButton.setToolTipText("Làm mới danh sách từ cơ sở dữ liệu");
        refreshButton.addActionListener(event -> {
            currentPage = 0;
            loadPatients();
        });
        UIStyle.secondaryButton(detailsButton);
        detailsButton.addActionListener(event -> showSelectedPatient(PatientDialog.Mode.DETAILS));
        if (canEdit()) {
            configurePrimaryButton(addButton);
            addButton.addActionListener(event -> openPatientDialog(
                    null, PatientDialog.Mode.CREATE));
            UIStyle.primaryButton(editButton);
            editButton.addActionListener(event -> showSelectedPatient(PatientDialog.Mode.EDIT));
        }
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout(16, 0));
        heading.setOpaque(false);
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new javax.swing.BoxLayout(labels, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Quản lý bệnh nhân");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(MainFrame.TEXT);
        JLabel description = new JLabel("Quản lý hồ sơ và thông tin bệnh nhân của phòng khám.");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        description.setForeground(MainFrame.MUTED);
        labels.add(title);
        labels.add(gap(5));
        labels.add(description);
        if (canEdit()) {
            heading.add(addButton, BorderLayout.EAST);
        }
        heading.add(labels, BorderLayout.WEST);
        return heading;
    }

    private JPanel createListCard() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(12, 14, 12, 14)));
        card.add(createToolbar(), BorderLayout.NORTH);

        UIStyle.table(table);
        table.setRowHeight(40);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setForeground(MainFrame.TEXT);
        table.setGridColor(MainFrame.BORDER);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(226, 248, 246));
        table.setSelectionForeground(MainFrame.TEXT);
        table.getColumnModel().getColumn(0).setPreferredWidth(110);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(90);
        table.getColumnModel().getColumn(4).setPreferredWidth(135);
        table.getColumnModel().getColumn(5).setPreferredWidth(135);
        table.getColumnModel().getColumn(5).setCellRenderer(new PatientStatusRenderer());
        table.getColumnModel().getColumn(6).setMinWidth(0);
        table.getColumnModel().getColumn(6).setMaxWidth(0);
        table.getColumnModel().getColumn(6).setWidth(0);
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                if (row >= 0) {
                    table.setRowSelectionInterval(row, row);
                    showCompactPatientPreview((BenhNhan) tableModel.getValueAt(
                            table.convertRowIndexToModel(row), 6));
                }
            }
        });
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateSelectionActions();
            }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    showSelectedPatient(PatientDialog.Mode.DETAILS);
                }
            }
        });
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 40));
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(MainFrame.MUTED);
        header.setFont(new Font("Segoe UI", Font.BOLD, 10));
        header.setReorderingAllowed(false);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel listAndDetail = new JPanel(new java.awt.GridBagLayout());
        listAndDetail.setOpaque(false);
        listAndDetail.setMinimumSize(new Dimension(0, 0));
        scroll.setPreferredSize(new Dimension(0, 0));
        scroll.setMinimumSize(new Dimension(0, 0));
        java.awt.GridBagConstraints tableConstraints = new java.awt.GridBagConstraints();
        tableConstraints.gridx = 0;
        tableConstraints.gridy = 0;
        tableConstraints.weightx = 0.70;
        tableConstraints.weighty = 1.0;
        tableConstraints.fill = java.awt.GridBagConstraints.BOTH;
        tableConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        listAndDetail.add(scroll, tableConstraints);

        patientDetail.setMinimumSize(new Dimension(240, 0));
        patientDetail.setBackground(Color.WHITE);
        patientDetail.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        showEmptyPatientPreview();
        java.awt.GridBagConstraints detailConstraints = new java.awt.GridBagConstraints();
        detailConstraints.gridx = 1;
        detailConstraints.gridy = 0;
        detailConstraints.weightx = 0.30;
        detailConstraints.weighty = 1.0;
        detailConstraints.fill = java.awt.GridBagConstraints.BOTH;
        listAndDetail.add(patientDetail, detailConstraints);
        card.add(listAndDetail, BorderLayout.CENTER);
        card.add(createFooter(), BorderLayout.SOUTH);
        return card;
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(0, 8));
        toolbar.setOpaque(false);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);

        searchField.setPreferredSize(new Dimension(380, 38));
        UIStyle.field(searchField);
        searchField.putClientProperty(
                "JTextField.placeholderText", "Tìm mã, họ tên, SĐT, email hoặc giấy tờ...");
        clearSearchButton.setText("Xóa bộ lọc");
        clearSearchButton.setToolTipText("Xóa nội dung tìm kiếm và các bộ lọc");
        UIStyle.secondaryButton(clearSearchButton);
        clearSearchButton.setText("Đặt lại bộ lọc");
        clearSearchButton.setIcon(new AppIcon("refresh", MainFrame.MUTED, 15));
        clearSearchButton.setForeground(MainFrame.MUTED);
        clearSearchButton.setBackground(Color.WHITE);
        clearSearchButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(8, 12, 8, 12)));
        clearSearchButton.putClientProperty("FlatLaf.style",
                "arc: 8; focusWidth: 0; hoverBackground: #F1F4F6");
        clearSearchButton.setPreferredSize(new Dimension(132, 38));
        clearSearchButton.addActionListener(event -> {
            searchField.setText("");
            genderFilter.setSelectedIndex(0);
            statusFilter.setSelectedIndex(0);
            resetAndLoad();
        });
        filters.add(searchField);
        genderFilter.setPreferredSize(new Dimension(158, 38));
        statusFilter.setPreferredSize(new Dimension(164, 38));
        UIStyle.comboBox(genderFilter);
        UIStyle.comboBox(statusFilter);
        genderFilter.addActionListener(event -> resetAndLoad());
        statusFilter.addActionListener(event -> resetAndLoad());
        filters.add(genderFilter);
        filters.add(statusFilter);
        filters.add(clearSearchButton);

        JPanel rowActions = new JPanel(new BorderLayout(8, 0));
        rowActions.setOpaque(false);
        listTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        listTitle.setForeground(MainFrame.TEXT);
        rowActions.add(listTitle, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        configureExportButton(exportExcelButton);
        configureExportButton(exportPdfButton);
        configureExportButton(printButton);
        standardizeButtonHeight(exportExcelButton);
        standardizeButtonHeight(exportPdfButton);
        standardizeButtonHeight(printButton);
        exportExcelButton.addActionListener(event -> exportPatients("excel"));
        exportPdfButton.addActionListener(event -> exportPatients("pdf"));
        printButton.addActionListener(event -> printPatients());
        buttons.add(refreshButton);
        buttons.add(exportExcelButton);
        buttons.add(exportPdfButton);
        buttons.add(printButton);
        rowActions.add(buttons, BorderLayout.EAST);
        toolbar.add(filters, BorderLayout.NORTH);
        toolbar.add(rowActions, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                searchTimer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                searchTimer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                searchTimer.restart();
            }
        });
        return toolbar;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(8, 0, 0, 0));
        JPanel left = new JPanel(new BorderLayout(12, 0));
        left.setOpaque(false);
        resultCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        resultCount.setForeground(MainFrame.MUTED);
        message.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        message.setForeground(MainFrame.MUTED);
        left.add(resultCount, BorderLayout.WEST);
        left.add(message, BorderLayout.CENTER);

        JPanel pages = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pages.setOpaque(false);
        previousButton.addActionListener(event -> {
            if (currentPage > 0) {
                currentPage--;
                loadPatients();
            }
        });
        nextButton.addActionListener(event -> {
            if (currentPage + 1 < totalPages) {
                currentPage++;
                loadPatients();
            }
        });
        pageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        pageLabel.setForeground(MainFrame.MUTED);
        pages.add(previousButton);
        pages.add(pageLabel);
        pages.add(nextButton);
        footer.add(left, BorderLayout.CENTER);
        footer.add(pages, BorderLayout.EAST);
        return footer;
    }

    private void resetAndLoad() {
        currentPage = 0;
        loadPatients();
    }

    private void loadPatients() {
        if (loading) {
            reloadAfterLoad = true;
            return;
        }
        loading = true;
        refreshButton.setEnabled(false);
        clearSearchButton.setEnabled(false);
        previousButton.setEnabled(false);
        nextButton.setEnabled(false);
        message.setForeground(MainFrame.MUTED);
        message.setText("Đang tải danh sách...");
        String gender = genderFilter.getSelectedIndex() == 0
                ? "" : (String) genderFilter.getSelectedItem();
        StatusFilter status = (StatusFilter) statusFilter.getSelectedItem();
        PatientFilter filter = new PatientFilter(
                searchField.getText().trim(), gender,
                status == null ? "" : status.value(), currentPage, PAGE_SIZE);

        new SwingWorker<PatientPage, Void>() {
            @Override
            protected PatientPage doInBackground() throws PatientException {
                return patientBUS.search(session, filter);
            }

            @Override
            protected void done() {
                try {
                    PatientPage page = get();
                    if (currentPage >= page.totalPages()) {
                        currentPage = page.totalPages() - 1;
                        reloadAfterLoad = true;
                    }
                    populateTable(page);
                    message.setText(page.totalCount() == 0
                            ? (filter.searchText().isBlank()
                                    ? "Chưa có hồ sơ bệnh nhân."
                                    : "Không tìm thấy bệnh nhân phù hợp.")
                            : " ");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    handleLoadFailure("Tải danh sách bị gián đoạn. Vui lòng thử lại.", exception);
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    handleLoadFailure(cause instanceof PatientException
                            ? cause.getMessage()
                            : "Không thể tải danh sách. Vui lòng kiểm tra kết nối cơ sở dữ liệu.",
                            cause);
                } finally {
                    loading = false;
                    refreshButton.setEnabled(true);
                    clearSearchButton.setEnabled(true);
                    updatePaginationControls();
                    updateSelectionActions();
                    boolean reload = reloadAfterLoad;
                    reloadAfterLoad = false;
                    if (reload) {
                        SwingUtilities.invokeLater(PatientPanel.this::loadPatients);
                    }
                }
            }
        }.execute();
    }

    private void populateTable(PatientPage page) {
        tableModel.setRowCount(0);
        for (BenhNhan patient : page.patients()) {
            tableModel.addRow(new Object[]{
                patient.maBenhNhan(),
                patient.hoTen(),
                patient.ngaySinh() == null ? "—" : patient.ngaySinh().format(DATE_FORMAT),
                patient.gioiTinh() == null ? "—" : patient.gioiTinh(),
                patient.soDienThoai() == null ? "—" : patient.soDienThoai(),
                "HoatDong".equals(patient.trangThai()) ? "Đang hoạt động" : "Tạm khóa"
            });
            tableModel.setValueAt(patient, tableModel.getRowCount() - 1, 6);
        }
        hoveredPatient = null;
        showEmptyPatientPreview();
        totalPages = page.totalPages();
        pageLabel.setText("Trang " + (page.page() + 1) + " / " + totalPages);
        int from = page.totalCount() == 0 ? 0 : page.page() * PAGE_SIZE + 1;
        int to = (int) Math.min(page.totalCount(), page.page() * PAGE_SIZE + page.patients().size());
        resultCount.setText("Hiển thị " + from + "–" + to + " trên "
                + page.totalCount() + " bệnh nhân");
    }

    private void showEmptyPatientPreview() {
        patientDetail.removeAll();
        patientDetail.add(previewHeader("HỒ SƠ BỆNH NHÂN", "Chọn một dòng để xem chi tiết"), BorderLayout.NORTH);
        JLabel hint = new JLabel("Rê chuột vào danh sách bên trái", SwingConstants.CENTER);
        hint.setForeground(MainFrame.MUTED);
        patientDetail.add(hint, BorderLayout.CENTER);
        patientDetail.revalidate();
        patientDetail.repaint();
    }

    private void showCompactPatientPreview(BenhNhan patient) {
        if (patient == null || patient == hoveredPatient) return;
        hoveredPatient = patient;
        patientDetail.removeAll();
        patientDetail.add(compactPreviewHeader(patient), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(10, 16, 8, 16));
        JPanel sections = new JPanel();
        sections.setOpaque(false);
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));
        sections.add(patientInfoSection("Thông tin cá nhân", new String[]{
            "Ngày sinh", patient.ngaySinh() == null ? "Chưa cập nhật" : patient.ngaySinh().format(DATE_FORMAT),
            "Giới tính", safePatient(patient.gioiTinh())}));
        sections.add(Box.createVerticalStrut(8));
        sections.add(patientInfoSection("Thông tin liên hệ", new String[]{
            "Điện thoại", safePatient(patient.soDienThoai()),
            "Email", safePatient(patient.email()),
            "Địa chỉ", safePatient(patient.diaChi())}));
        body.add(sections, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        patientDetail.add(scroll, BorderLayout.CENTER);
        patientDetail.add(createPreviewActions(), BorderLayout.SOUTH);
        patientDetail.revalidate();
        patientDetail.repaint();
    }

    private JPanel compactPreviewHeader(BenhNhan patient) {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(MainFrame.NAVY);
        header.setBorder(new EmptyBorder(16, 16, 16, 16));
        JLabel avatar = new CircularAvatarLabel(patientInitials(patient.hoTen()));
        avatar.setPreferredSize(new Dimension(56, 56));
        avatar.setMinimumSize(new Dimension(56, 56));
        avatar.setMaximumSize(new Dimension(56, 56));
        avatar.setBackground(new Color(218, 250, 245));
        avatar.setForeground(new Color(17, 143, 132));
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 16));
        JPanel avatarSlot = new JPanel(new GridBagLayout());
        avatarSlot.setOpaque(false);
        avatarSlot.setPreferredSize(new Dimension(56, 56));
        avatarSlot.setMinimumSize(new Dimension(56, 56));
        avatarSlot.setMaximumSize(new Dimension(56, 56));
        avatarSlot.add(avatar);
        header.add(avatarSlot, BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(safePatient(patient.hoTen()));
        name.setFont(new Font("Segoe UI", Font.BOLD, 15));
        name.setForeground(Color.WHITE);
        JLabel id = new JLabel(safePatient(patient.maBenhNhan()));
        id.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        id.setForeground(new Color(203, 213, 225));
        JLabel status = new JLabel("HoatDong".equals(patient.trangThai()) ? "Đang hoạt động" : "Tạm khóa");
        status.setOpaque(true);
        status.setBackground("HoatDong".equals(patient.trangThai()) ? new Color(21, 149, 112) : new Color(197, 138, 37));
        status.setForeground(Color.WHITE);
        status.setFont(new Font("Segoe UI", Font.BOLD, 10));
        status.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        status.putClientProperty("FlatLaf.style", "arc: 999");
        status.setAlignmentX(LEFT_ALIGNMENT);
        text.add(name);
        text.add(Box.createVerticalStrut(2));
        text.add(id);
        text.add(Box.createVerticalStrut(4));
        text.add(status);
        header.add(text, BorderLayout.CENTER);
        return header;
    }

    private JPanel patientInfoSection(String title, String[] values) {
        JPanel section = new JPanel(new BorderLayout(0, 4));
        section.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(MainFrame.TEAL);
        section.add(heading, BorderLayout.NORTH);
        JPanel rows = new JPanel(new GridBagLayout());
        rows.setOpaque(false);
        for (int i = 0; i < values.length; i += 2) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0; labelConstraints.gridy = i / 2;
            labelConstraints.anchor = GridBagConstraints.NORTHWEST;
            labelConstraints.insets = new Insets(3, 0, 3, 10);
            JLabel label = new JLabel(values[i]);
            label.setForeground(MainFrame.MUTED);
            label.setPreferredSize(new Dimension(100, label.getPreferredSize().height));
            rows.add(label, labelConstraints);
            GridBagConstraints valueConstraints = new GridBagConstraints();
            valueConstraints.gridx = 1; valueConstraints.gridy = i / 2;
            valueConstraints.weightx = 1; valueConstraints.fill = GridBagConstraints.HORIZONTAL;
            valueConstraints.anchor = GridBagConstraints.NORTHWEST;
            valueConstraints.insets = new Insets(3, 0, 3, 0);
            JTextArea value = new JTextArea(safePatient(values[i + 1]));
            value.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            value.setForeground(MainFrame.TEXT);
            value.setBackground(Color.WHITE);
            value.setLineWrap(true);
            value.setWrapStyleWord(true);
            value.setEditable(false);
            value.setFocusable(false);
            value.setBorder(null);
            value.setOpaque(false);
            value.setRows(1);
            value.setMinimumSize(new Dimension(0, value.getPreferredSize().height));
            value.setPreferredSize(new Dimension(0, value.getPreferredSize().height));
            valueConstraints.weighty = 0;
            valueConstraints.fill = GridBagConstraints.BOTH;
            rows.add(value, valueConstraints);
        }
        section.add(rows, BorderLayout.CENTER);
        JPanel separator = new JPanel();
        separator.setBackground(MainFrame.BORDER);
        separator.setPreferredSize(new Dimension(1, 1));
        section.add(separator, BorderLayout.SOUTH);
        return section;
    }

    private void showPatientPreview(BenhNhan patient) {
        if (patient == null || patient == hoveredPatient) return;
        hoveredPatient = patient;
        patientDetail.removeAll();
        JPanel body = new JPanel();
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(12, 16, 12, 16));
        body.setLayout(new javax.swing.BoxLayout(body, javax.swing.BoxLayout.Y_AXIS));
        JLabel avatar = new CircularAvatarLabel(patientInitials(patient.hoTen()));
        avatar.setAlignmentX(CENTER_ALIGNMENT);
        avatar.setPreferredSize(new Dimension(50, 50));
        avatar.setMaximumSize(new Dimension(50, 50));
        avatar.setBackground(new Color(218, 250, 245));
        avatar.setForeground(new Color(17, 143, 132));
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 16));
        body.add(avatar);
        body.add(Box.createVerticalStrut(9));
        JLabel name = new JLabel(safePatient(patient.hoTen()), SwingConstants.CENTER);
        name.setAlignmentX(CENTER_ALIGNMENT);
        name.setFont(new Font("Segoe UI", Font.BOLD, 16));
        name.setForeground(MainFrame.TEXT);
        body.add(name);
        body.add(Box.createVerticalStrut(3));
        JLabel id = new JLabel(safePatient(patient.maBenhNhan()), SwingConstants.CENTER);
        id.setAlignmentX(CENTER_ALIGNMENT);
        id.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        id.setForeground(MainFrame.MUTED);
        body.add(id);
        body.add(Box.createVerticalStrut(10));
        body.add(detailSeparator());
        body.add(Box.createVerticalStrut(8));
        body.add(detailRow("Ngày sinh", patient.ngaySinh() == null
                ? "Chưa cập nhật" : patient.ngaySinh().format(DATE_FORMAT)));
        body.add(detailRow("Giới tính", safePatient(patient.gioiTinh())));
        body.add(detailRow("Điện thoại", safePatient(patient.soDienThoai())));
        body.add(detailRow("Trạng thái", "HoatDong".equals(patient.trangThai())
                ? "Đang hoạt động" : "Tạm khóa"));
        body.add(Box.createVerticalGlue());
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        patientDetail.add(previewHeader("Hồ sơ bệnh nhân", ""), BorderLayout.NORTH);
        patientDetail.add(scroll, BorderLayout.CENTER);
        patientDetail.add(createPreviewActions(), BorderLayout.SOUTH);
        patientDetail.revalidate();
        patientDetail.repaint();
    }

    private JPanel createPreviewActions() {
        JPanel actions = new JPanel(new GridLayout(1, canEdit() ? 2 : 1, 8, 0));
        actions.setBackground(Color.WHITE);
        actions.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, MainFrame.BORDER),
                new EmptyBorder(6, 12, 8, 12)));
        detailsButton.setPreferredSize(new Dimension(0, 38));
        detailsButton.setMinimumSize(new Dimension(0, 38));
        detailsButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        detailsButton.setText("Xem chi tiết");
        actions.add(detailsButton);
        if (canEdit()) {
            editButton.setText("Chỉnh sửa");
            editButton.setPreferredSize(new Dimension(0, 38));
            editButton.setMinimumSize(new Dimension(0, 38));
            editButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            actions.add(editButton);
        }
        return actions;
    }

    private JPanel detailSeparator() {
        JPanel separator = new JPanel();
        separator.setBackground(MainFrame.BORDER);
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        separator.setPreferredSize(new Dimension(1, 1));
        return separator;
    }

    private JPanel detailRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        JLabel key = new JLabel(label);
        key.setForeground(MainFrame.MUTED);
        JLabel text = new JLabel(value, SwingConstants.RIGHT);
        text.setForeground(MainFrame.TEXT);
        row.add(key, BorderLayout.WEST);
        row.add(text, BorderLayout.EAST);
        return row;
    }

    private static String patientInitials(String name) {
        String value = safePatient(name).trim();
        if (value.isBlank() || "Chưa cập nhật".equals(value)) return "BN";
        String[] words = value.split("\\s+");
        if (words.length == 1) return words[0].substring(0, 1).toUpperCase();
        return (words[0].substring(0, 1) + words[words.length - 1].substring(0, 1)).toUpperCase();
    }

    private JPanel previewHeader(String title, String subtitle) {
        JPanel panel = new JPanel();
        panel.setBackground(MainFrame.NAVY);
        panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel main = new JLabel(title);
        main.setForeground(Color.WHITE);
        main.setFont(new Font("Segoe UI", Font.BOLD, 15));
        JLabel sub = new JLabel(subtitle);
        sub.setForeground(new Color(190, 215, 226));
        panel.add(main);
        if (subtitle == null || subtitle.isBlank()) {
            panel.setPreferredSize(new Dimension(0, 52));
            panel.setMinimumSize(new Dimension(0, 52));
            panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
            return panel;
        }
        panel.add(Box.createVerticalStrut(4));
        panel.add(sub);
        return panel;
    }

    private JPanel patientGroup(String title, String[] values) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
        panel.setAlignmentX(LEFT_ALIGNMENT);
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(MainFrame.TEXT);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(heading);
        panel.add(Box.createVerticalStrut(7));
        for (int i = 0; i < values.length; i += 2) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            JLabel key = new JLabel(values[i]);
            key.setForeground(MainFrame.MUTED);
            JLabel value = new JLabel("<html>" + values[i + 1] + "</html>");
            value.setForeground(MainFrame.TEXT);
            row.add(key, BorderLayout.WEST);
            row.add(value, BorderLayout.CENTER);
            panel.add(row);
            panel.add(Box.createVerticalStrut(5));
        }
        return panel;
    }

    private static String safePatient(Object value) {
        return value == null || value.toString().isBlank() ? "Chưa cập nhật" : value.toString();
    }

    private void handleLoadFailure(String error, Throwable cause) {
        tableModel.setRowCount(0);
        currentPage = 0;
        totalPages = 1;
        pageLabel.setText("Trang 1 / 1");
        resultCount.setText("Không tải được dữ liệu");
        message.setForeground(new Color(190, 62, 62));
        message.setText(error);
        if (!(cause instanceof PatientException)) {
            LOGGER.log(Level.SEVERE, "Unexpected error while loading patients.", cause);
        }
    }

    private void updatePaginationControls() {
        previousButton.setEnabled(!loading && currentPage > 0);
        nextButton.setEnabled(!loading && currentPage + 1 < totalPages);
    }

    private void showSelectedPatient(PatientDialog.Mode mode) {
        String patientId = selectedPatientId();
        if (patientId == null) {
            return;
        }
        setActionButtonsEnabled(false);
        message.setForeground(MainFrame.MUTED);
        message.setText("Đang tải hồ sơ...");
        new SwingWorker<BenhNhan, Void>() {
            @Override
            protected BenhNhan doInBackground() throws PatientException {
                return patientBUS.getById(session, patientId);
            }

            @Override
            protected void done() {
                try {
                    BenhNhan patient = get();
                    message.setText(" ");
                    openPatientDialog(patient, mode);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showActionError("Tải hồ sơ bị gián đoạn.", exception);
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    showActionError(cause instanceof PatientException
                            ? cause.getMessage() : "Không thể tải hồ sơ bệnh nhân.", cause);
                } finally {
                    updateSelectionActions();
                }
            }
        }.execute();
    }

    private void openPatientDialog(BenhNhan patient, PatientDialog.Mode mode) {
        PatientDialog dialog = new PatientDialog(
                (java.awt.Frame) SwingUtilities.getWindowAncestor(this),
                session, patientBUS, patient, mode,
                patientId -> {
                    message.setForeground(new Color(45, 130, 90));
                    message.setText("Đã lưu hồ sơ " + patientId + ".");
                    loadPatients();
                });
        dialog.setVisible(true);
    }

    private void changeSelectedPatientStatus() {
        String patientId = selectedPatientId();
        if (patientId == null || !canEdit()) {
            return;
        }
        String displayedStatus = String.valueOf(tableModel.getValueAt(
                table.convertRowIndexToModel(table.getSelectedRow()), 6));
        boolean currentlyActive = "Đang hoạt động".equals(displayedStatus);
        String newStatus = currentlyActive ? "TamKhoa" : "HoatDong";
        String action = currentlyActive ? "tạm khóa" : "kích hoạt lại";
        int answer = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn " + action + " hồ sơ " + patientId + "?\n"
                        + "Hồ sơ và lịch sử khám sẽ được giữ nguyên.",
                "Xác nhận cập nhật trạng thái",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        setActionButtonsEnabled(false);
        message.setForeground(MainFrame.MUTED);
        message.setText("Đang cập nhật trạng thái...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws PatientException {
                patientBUS.updateStatus(session, patientId, newStatus);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    message.setForeground(new Color(45, 130, 90));
                    message.setText(currentlyActive
                            ? "Đã tạm khóa hồ sơ " + patientId + "."
                            : "Đã kích hoạt lại hồ sơ " + patientId + ".");
                    loadPatients();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showActionError("Cập nhật trạng thái bị gián đoạn.", exception);
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    showActionError(cause instanceof PatientException
                            ? cause.getMessage() : "Không thể cập nhật trạng thái.", cause);
                } finally {
                    updateSelectionActions();
                }
            }
        }.execute();
    }

    private void showActionError(String error, Throwable cause) {
        message.setForeground(new Color(190, 62, 62));
        message.setText(error);
        if (!(cause instanceof PatientException)) {
            LOGGER.log(Level.SEVERE, "Unexpected patient action error.", cause);
        }
    }

    private String selectedPatientId() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        return String.valueOf(tableModel.getValueAt(modelRow, 0));
    }

    private void updateSelectionActions() {
        boolean selected = table.getSelectedRow() >= 0 && !loading;
        detailsButton.setEnabled(selected);
        if (canEdit()) {
            editButton.setEnabled(selected);
            statusButton.setEnabled(selected);
            if (selected) {
                int modelRow = table.convertRowIndexToModel(table.getSelectedRow());
                String status = String.valueOf(tableModel.getValueAt(modelRow, 6));
                statusButton.setText("Đang hoạt động".equals(status) ? "Tạm khóa" : "Kích hoạt");
            } else {
                statusButton.setText("Tạm khóa");
            }
        }
    }

    private void setActionButtonsEnabled(boolean enabled) {
        detailsButton.setEnabled(enabled);
        if (canEdit()) {
            editButton.setEnabled(enabled);
            statusButton.setEnabled(enabled);
        }
    }

    private boolean canEdit() {
        return session.hasPermission("BN_SUA");
    }

    private void configureExportButton(JButton button) {
        if ("Excel".equals(button.getText())) {
            UIStyle.successButton(button);
        } else if ("PDF".equals(button.getText())) {
            UIStyle.dangerButton(button);
        } else if ("In".equals(button.getText())) {
            UIStyle.lightInfoButton(button);
        } else {
            UIStyle.secondaryButton(button);
        }
        button.setToolTipText("Xuất toàn bộ danh sách theo bộ lọc hiện tại");
    }

    private void standardizeButtonHeight(JButton button) {
        int width = Math.max(button.getPreferredSize().width, 72);
        button.setPreferredSize(new Dimension(width, 38));
        button.setMinimumSize(new Dimension(0, 38));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
    }

    private void printPatients() {
        try {
            new ExportPermissionService().require(session, "BN_XEM");
            if (table.getRowCount() == 0) {
                UIStyle.showInfo(this, "Không có dữ liệu để in.");
                return;
            }
            if (!new PrintService().print(table)) {
                UIStyle.showInfo(this, "Đã hủy thao tác in.");
            }
        } catch (SecurityException | PrinterException exception) {
            UIStyle.showError(this, "Không thể in danh sách bệnh nhân: " + exception.getMessage());
        }
    }

    private void exportPatients(String format) {
        try {
            new ExportPermissionService().require(session, "BN_XEM");
        } catch (SecurityException exception) {
            UIStyle.showError(this, exception.getMessage());
            return;
        }
        JFileChooser chooser = new JFileChooser();
        String extension = "excel".equals(format) ? ".xlsx" : ".pdf";
        chooser.setSelectedFile(new File("danh-sach-benh-nhan" + extension));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase().endsWith(extension)) {
            target = target.resolveSibling(target.getFileName() + extension);
        }
        Path finalTarget = target;
        setExportButtonsEnabled(false);
        message.setText("Đang lấy toàn bộ dữ liệu theo bộ lọc...");
        new SwingWorker<ReportDocument, Void>() {
            @Override
            protected ReportDocument doInBackground() throws PatientException {
                return buildPatientReport();
            }

            @Override
            protected void done() {
                try {
                    ReportDocument report = get();
                    if ("excel".equals(format)) {
                        new ExcelExportService().export(report, finalTarget);
                    } else {
                        new PdfExportService().export(report, finalTarget);
                    }
                    message.setText("Đã xuất " + finalTarget.getFileName() + ".");
                    UIStyle.showSuccess(PatientPanel.this,
                            "Đã xuất thành công: " + finalTarget.getFileName());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    UIStyle.showError(PatientPanel.this, "Tác vụ xuất bị gián đoạn.");
                } catch (ExecutionException | ExportException exception) {
                    Throwable cause = exception instanceof ExecutionException
                            ? exception.getCause() : exception;
                    UIStyle.showError(PatientPanel.this, "Không thể xuất file: " + cause.getMessage());
                    LOGGER.log(Level.WARNING, "Patient export failed.", cause);
                } finally {
                    setExportButtonsEnabled(true);
                }
            }
        }.execute();
    }

    private ReportDocument buildPatientReport() throws PatientException {
        List<BenhNhan> patients = new ArrayList<>();
        PatientPage first = patientBUS.search(session, currentFilter(0));
        patients.addAll(first.patients());
        for (int page = 1; page < first.totalPages(); page++) {
            patients.addAll(patientBUS.search(session, currentFilter(page)).patients());
        }
        List<List<Object>> rows = patients.stream().map(patient -> {
            List<Object> row = new ArrayList<>();
            row.add(patient.maBenhNhan());
            row.add(patient.hoTen());
            row.add(patient.ngaySinh());
            row.add(patient.gioiTinh());
            row.add(patient.soDienThoai());
            row.add(patient.email());
            row.add(patient.trangThai());
            return row;
        }).toList();
        return new ReportDocument(
                "Danh sách bệnh nhân",
                "danh-sach-benh-nhan",
                session.getEmployeeName(),
                LocalDateTime.now(),
                List.of("Mã bệnh nhân", "Họ tên", "Ngày sinh", "Giới tính",
                        "Số điện thoại", "Email", "Trạng thái"),
                rows);
    }

    private PatientFilter currentFilter(int page) {
        String gender = genderFilter.getSelectedIndex() == 0
                ? "" : (String) genderFilter.getSelectedItem();
        StatusFilter status = (StatusFilter) statusFilter.getSelectedItem();
        return new PatientFilter(searchField.getText().trim(), gender,
                status == null ? "" : status.value(), page, 100);
    }

    private void setExportButtonsEnabled(boolean enabled) {
        exportExcelButton.setEnabled(enabled);
        exportPdfButton.setEnabled(enabled);
        printButton.setEnabled(enabled);
    }

    private void configurePrimaryButton(JButton button) {
        button.setText("Thêm bệnh nhân");
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setForeground(Color.WHITE);
        button.setBackground(MainFrame.BLUE);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setIcon(new AppIcon("add", Color.WHITE, 15));
        button.setIconTextGap(8);
        button.setMargin(new java.awt.Insets(8, 14, 8, 14));
        button.setPreferredSize(new Dimension(Math.max(button.getPreferredSize().width, 150), 38));
        button.setMinimumSize(new Dimension(0, 38));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        button.putClientProperty("FlatLaf.style", "arc: 8; focusWidth: 0");
    }

    private JPanel gap(int height) {
        JPanel gap = new JPanel();
        gap.setOpaque(false);
        gap.setPreferredSize(new Dimension(1, height));
        gap.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return gap;
    }

    private static final class CircularAvatarLabel extends JLabel {
        CircularAvatarLabel(String text) {
            super(text, SwingConstants.CENTER);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private record StatusFilter(String label, String value) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class PatientStatusRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, selected, focus, row, column);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            label.setHorizontalAlignment(SwingConstants.CENTER);
            if ("Tạm khóa".equals(value)) {
                label.setForeground(new Color(173, 114, 35));
            } else {
                label.setForeground(new Color(28, 125, 117));
            }
            return label;
        }
    }
}
