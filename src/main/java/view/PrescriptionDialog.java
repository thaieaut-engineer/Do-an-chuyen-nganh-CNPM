package view;

import bus.prescription.PrescriptionException;
import bus.prescription.DonThuocBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.LongConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import model.auth.AuthenticatedSession;
import model.prescription.EligiblePrescriptionVisit;
import model.prescription.MedicationCatalogItem;
import model.prescription.PrescriptionDetail;
import model.prescription.PrescriptionDraft;
import model.prescription.PrescriptionLineDetail;
import model.prescription.PrescriptionLineDraft;

final class PrescriptionDialog extends JDialog {
    private static final Logger LOGGER =
            Logger.getLogger(PrescriptionDialog.class.getName());

    private final AuthenticatedSession session;
    private final DonThuocBUS prescriptionBUS;
    private final Long prescriptionId;
    private final LongConsumer onSaved;
    private final JComboBox<EligiblePrescriptionVisit> visitCombo = new JComboBox<>();
    private final JComboBox<MedicationCatalogItem> medicationCombo = new JComboBox<>();
    private final JTextField medicationSearch = new JTextField();
    private final JTextField doseField = new JTextField();
    private final JTextField routeField = new JTextField();
    private final JTextField frequencyField = new JTextField();
    private final JTextField durationField = new JTextField();
    private final JTextField quantityField = new JTextField("1");
    private final JTextField unitField = new JTextField();
    private final JTextArea instructionsField = new JTextArea(3, 24);
    private final JTextArea directionsField = new JTextArea(2, 30);
    private final JLabel visitInfo = new JLabel(" ");
    private final JLabel patientSummary = new JLabel("—");
    private final JLabel doctorSummary = new JLabel("—");
    private final JLabel recordSummary = new JLabel("—");
    private final JLabel lineCountLabel = new JLabel("03. DANH SÁCH THUỐC TRONG ĐƠN (0)");
    private final JLabel message = new JLabel(" ");
    private final JButton addLineButton = new JButton("Thêm thuốc");
    private final JButton newLineButton = new JButton("Nhập lại");
    private final JButton editLineButton = new JButton("Chỉnh sửa thuốc");
    private final JButton removeLineButton = new JButton("Xóa thuốc");
    private final JButton saveButton = new JButton("Lưu đơn thuốc");
    private final JButton cancelButton = new JButton("Đóng");
    private final DefaultTableModel lineModel = new DefaultTableModel(
            new Object[]{"Mã thuốc", "Tên thuốc", "Liều dùng", "Đường dùng",
                "Tần suất", "Thời gian", "Số lượng", "Đơn vị", "Hướng dẫn"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable lineTable = new JTable(lineModel);
    private List<EligiblePrescriptionVisit> eligibleVisits = List.of();
    private List<MedicationCatalogItem> medications = List.of();
    private final List<LineRow> lines = new ArrayList<>();
    private PrescriptionDetail loadedDetail;
    private boolean loading = true;
    private boolean saving;
    private boolean allowSave;
    private int editingRow = -1;

    PrescriptionDialog(
            java.awt.Window owner,
            AuthenticatedSession session,
            DonThuocBUS prescriptionBUS,
            Long prescriptionId,
            LongConsumer onSaved) {
        super(owner,
                prescriptionId == null ? "Tạo đơn thuốc" : "Chỉnh sửa đơn thuốc",
                ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.prescriptionBUS = prescriptionBUS;
        this.prescriptionId = prescriptionId;
        this.onSaved = onSaved;
        setUndecorated(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        Dimension available = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds().getSize();
        int dialogWidth = Math.max(700, Math.min(1120, available.width - 24));
        int dialogHeight = Math.max(420, Math.min(740, available.height - 16));
        setMinimumSize(new Dimension(
                Math.min(780, dialogWidth), Math.min(460, dialogHeight)));
        setSize(dialogWidth, dialogHeight);
        setLocationRelativeTo(null);
        configureEvents();
        loadData();
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(242, 246, 250));
        root.add(createHeader(), BorderLayout.NORTH);

        JPanel contentPanel = new DialogContentPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(new Color(242, 246, 250));
        contentPanel.setBorder(new EmptyBorder(12, 14, 14, 14));

        contentPanel.add(createSection("01. THÔNG TIN LƯỢT KHÁM", createVisitContext()));
        contentPanel.add(Box.createVerticalStrut(8));
        contentPanel.add(createSection("02. THÊM THUỐC VÀO ĐƠN", createMedicationForm()));
        contentPanel.add(Box.createVerticalStrut(8));

        configureLineTable();
        JScrollPane tableScroll = new JScrollPane(lineTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.setPreferredSize(new Dimension(0, 170));
        tableScroll.setMinimumSize(new Dimension(100, 120));
        JPanel tableContent = new JPanel(new BorderLayout(0, 8));
        tableContent.setOpaque(false);
        JPanel tableActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tableActions.setOpaque(false);
        styleButton(editLineButton, false);
        styleButton(removeLineButton, false);
        editLineButton.addActionListener(event -> {
            if (lineTable.getSelectedRow() < 0) {
                setMessage("Chọn một thuốc trong danh sách để chỉnh sửa.", true);
                return;
            }
            loadSelectedLine();
        });
        tableActions.add(editLineButton);
        tableActions.add(removeLineButton);
        tableContent.add(tableActions, BorderLayout.NORTH);
        tableContent.add(tableScroll, BorderLayout.CENTER);
        contentPanel.add(createSection(lineCountLabel, tableContent));
        contentPanel.add(Box.createVerticalStrut(8));

        directionsField.setLineWrap(true);
        directionsField.setWrapStyleWord(true);
        view.component.UIStyle.textArea(directionsField);
        directionsField.setPreferredSize(new Dimension(0, 48));
        contentPanel.add(createSection("04. LỜI DẶN CỦA BÁC SĨ", directionsField));

        JScrollPane contentScroll = new JScrollPane(contentPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        contentScroll.setBorder(null);
        contentScroll.getViewport().setBackground(new Color(242, 246, 250));
        contentScroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(contentScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, MainFrame.BORDER),
                new EmptyBorder(10, 16, 12, 14)));
        message.setForeground(MainFrame.MUTED);
        message.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        footer.add(message, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        cancelButton.addActionListener(event -> dispose());
        styleButton(cancelButton, false);
        styleButton(saveButton, true);
        saveButton.addActionListener(event -> save());
        actions.add(cancelButton);
        actions.add(saveButton);
        footer.add(actions, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(saveButton);
        setControlsEnabled(false);
        return root;
    }

    private JPanel createVisitContext() {
        JPanel context = new JPanel(new BorderLayout(0, 10));
        context.setOpaque(false);
        JPanel visitSelection = new JPanel(new BorderLayout(8, 0));
        visitSelection.setOpaque(false);
        JLabel visitLabel = new JLabel(prescriptionId == null ? "Lượt khám *" : "Mã đơn thuốc");
        visitLabel.setForeground(MainFrame.TEXT);
        visitLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        visitSelection.add(visitLabel, BorderLayout.WEST);
        if (prescriptionId == null) {
            visitSelection.add(visitCombo, BorderLayout.CENTER);
        } else {
            JLabel id = new JLabel(prescriptionId.toString());
            id.setForeground(MainFrame.TEXT);
            visitSelection.add(id, BorderLayout.CENTER);
        }
        view.component.UIStyle.comboBox(visitCombo);
        visitCombo.setPreferredSize(new Dimension(0, 36));
        visitCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, selected, focused);
                if (value instanceof EligiblePrescriptionVisit visit) {
                    label.setText("Lượt " + visit.maLuotKham() + " · "
                            + safe(visit.tenBenhNhan()) + " · "
                            + safe(visit.tenBacSi()) + " · "
                            + displayStatus(visit.trangThaiLuotKham()));
                }
                return label;
            }
        });
        context.add(visitSelection, BorderLayout.NORTH);
        JPanel infoColumns = new JPanel(new GridLayout(1, 3, 10, 0));
        infoColumns.setOpaque(false);
        infoColumns.add(infoCard("Bệnh nhân", patientSummary));
        infoColumns.add(infoCard("Bác sĩ phụ trách", doctorSummary));
        infoColumns.add(infoCard("Phiếu khám", recordSummary));
        context.add(infoColumns, BorderLayout.CENTER);
        return context;
    }

    private JPanel createSection(String title, JComponent content) {
        JLabel heading = new JLabel(title);
        heading.setForeground(MainFrame.TEAL);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 11));
        return createSection(heading, content);
    }

    private JPanel createSection(JLabel heading, JComponent content) {
        JPanel section = new JPanel(new BorderLayout(0, 8));
        section.setBackground(Color.WHITE);
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(10, 12, 12, 12)));
        section.setAlignmentX(LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10000));
        heading.setForeground(MainFrame.TEAL);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 11));
        section.add(heading, BorderLayout.NORTH);
        section.add(content, BorderLayout.CENTER);
        return section;
    }

    private JPanel infoCard(String title, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(0, 3));
        card.setBackground(new Color(247, 249, 252));
        card.setBorder(new EmptyBorder(7, 9, 7, 9));
        JLabel label = new JLabel(title);
        label.setForeground(MainFrame.MUTED);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        value.setForeground(MainFrame.TEXT);
        value.setFont(new Font("Segoe UI", Font.BOLD, 11));
        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(MainFrame.NAVY);
        header.setBorder(new EmptyBorder(12, 18, 12, 12));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(prescriptionId == null ? "Tạo đơn thuốc" : "Chỉnh sửa đơn thuốc");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        JLabel subtitle = new JLabel("Kê đơn thuốc cho bệnh nhân theo lượt khám");
        subtitle.setForeground(new Color(190, 215, 226));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        labels.add(title);
        labels.add(Box.createVerticalStrut(3));
        labels.add(subtitle);
        header.add(labels, BorderLayout.WEST);
        JButton close = new JButton("×");
        close.setForeground(Color.WHITE);
        close.setFont(new Font("Segoe UI", Font.BOLD, 20));
        close.setBorderPainted(false);
        close.setContentAreaFilled(false);
        close.setFocusPainted(false);
        close.addActionListener(event -> dispose());
        header.add(close, BorderLayout.EAST);
        return header;
    }

    private JPanel createMedicationForm() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);
        medicationSearch.setPreferredSize(new Dimension(150, 34));
        medicationCombo.setPreferredSize(new Dimension(240, 34));
        doseField.setPreferredSize(new Dimension(130, 34));
        routeField.setPreferredSize(new Dimension(120, 34));
        frequencyField.setPreferredSize(new Dimension(135, 34));
        durationField.setPreferredSize(new Dimension(115, 34));
        quantityField.setPreferredSize(new Dimension(90, 34));
        unitField.setPreferredSize(new Dimension(90, 34));
        instructionsField.setLineWrap(true);
        instructionsField.setWrapStyleWord(true);
        instructionsField.setRows(2);
        instructionsField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        instructionsField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(5, 6, 5, 6)));
        view.component.UIStyle.field(medicationSearch);
        view.component.UIStyle.comboBox(medicationCombo);
        view.component.UIStyle.field(doseField);
        view.component.UIStyle.field(routeField);
        view.component.UIStyle.field(frequencyField);
        view.component.UIStyle.field(durationField);
        view.component.UIStyle.field(quantityField);
        view.component.UIStyle.field(unitField);
        view.component.UIStyle.textArea(instructionsField);

        JScrollPane instructionScroll = new JScrollPane(instructionsField);
        instructionScroll.setPreferredSize(new Dimension(300, 62));
        instructionScroll.setMinimumSize(new Dimension(260, 58));

        addLineButton.addActionListener(event -> addOrUpdateLine());
        newLineButton.addActionListener(event -> clearLineEditor());
        removeLineButton.addActionListener(event -> removeSelectedLine());

        JPanel medicineRow = createFieldRow(
                new String[]{"Tìm thuốc", "Thuốc *", "Liều *"},
                new JComponent[]{medicationSearch, medicationCombo, doseField},
                new double[]{0.24, 0.48, 0.28});
        JPanel usageRow = createFieldRow(
                new String[]{"Đường dùng", "Tần suất", "Thời gian", "Số lượng *", "Đơn vị"},
                new JComponent[]{routeField, frequencyField, durationField,
                    quantityField, unitField},
                new double[]{0.22, 0.24, 0.21, 0.15, 0.18});
        medicineRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        usageRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        JPanel instructionGroup = createFieldGroup("Hướng dẫn", instructionScroll);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        styleButton(addLineButton, true);
        styleButton(newLineButton, false);
        styleButton(removeLineButton, false);
        actions.add(addLineButton);
        actions.add(newLineButton);
        instructionGroup.setPreferredSize(new Dimension(300, 72));
        instructionGroup.setMinimumSize(new Dimension(260, 68));
        instructionGroup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        instructionGroup.setAlignmentX(LEFT_ALIGNMENT);

        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.add(medicineRow);
        fields.add(Box.createVerticalStrut(8));
        fields.add(usageRow);
        fields.add(Box.createVerticalStrut(8));
        fields.add(instructionGroup);
        fields.add(Box.createVerticalStrut(8));
        actions.setAlignmentX(LEFT_ALIGNMENT);
        fields.add(actions);
        card.add(fields);
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));
        return card;
    }

    private void styleButton(JButton button, boolean primary) {
        if (primary) {
            view.component.UIStyle.primaryButton(button);
        } else {
            view.component.UIStyle.secondaryButton(button);
        }
        button.putClientProperty("JButton.buttonType", "roundRect");
        button.putClientProperty("FlatLaf.style", "arc: 7; focusWidth: 0");
        button.setMargin(new Insets(7, 12, 7, 12));
        Dimension preferred = button.getPreferredSize();
        button.setPreferredSize(new Dimension(preferred.width, 36));
    }

    private JPanel createFieldRow(
            String[] labels, JComponent[] fields, double[] columnWeights) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        for (int i = 0; i < fields.length; i++) {
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = i;
            constraints.gridy = 0;
            constraints.weightx = columnWeights[i];
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.anchor = GridBagConstraints.NORTHWEST;
            constraints.insets = new Insets(0, i == 0 ? 0 : 8, 0, 0);
            row.add(createFieldGroup(labels[i], fields[i]), constraints);
        }
        row.setAlignmentX(LEFT_ALIGNMENT);
        return row;
    }

    private JPanel createFieldGroup(String label, JComponent field) {
        JPanel group = new JPanel(new BorderLayout(0, 5));
        group.setOpaque(false);
        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setForeground(MainFrame.MUTED);
        fieldLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        group.add(fieldLabel, BorderLayout.NORTH);
        group.add(field, BorderLayout.CENTER);
        return group;
    }

    private void configureLineTable() {
        lineTable.setRowHeight(34);
        lineTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        lineTable.setFillsViewportHeight(true);
        lineTable.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lineTable.setGridColor(MainFrame.BORDER);
        lineTable.setShowVerticalLines(false);
        lineTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        JTableHeader header = lineTable.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 10));
        header.setPreferredSize(new Dimension(0, 34));
        header.setForeground(MainFrame.MUTED);
        header.setBackground(new Color(0xF5F7FA));
        header.setReorderingAllowed(false);
        int[] widths = {90, 150, 125, 90, 150, 105, 80, 75, 240};
        for (int i = 0; i < widths.length; i++) {
            lineTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        lineTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                loadSelectedLine();
            }
        });
    }

    private void configureEvents() {
        visitCombo.addActionListener(event -> showSelectedVisit());
        medicationSearch.addActionListener(event -> loadMedications());
    }

    private void loadData() {
        setMessage(prescriptionId == null
                ? "Đang tải lượt khám và danh mục thuốc..."
                : "Đang tải đơn thuốc và danh mục thuốc...", false);
        new SwingWorker<DialogData, Void>() {
            @Override
            protected DialogData doInBackground() throws PrescriptionException {
                List<EligiblePrescriptionVisit> visits = prescriptionId == null
                        ? prescriptionBUS.getEligibleVisits(session) : List.of();
                List<MedicationCatalogItem> medicineList =
                        prescriptionBUS.getMedications(session, "");
                PrescriptionDetail detail = prescriptionId == null
                        ? null : prescriptionBUS.getById(session, prescriptionId);
                return new DialogData(visits, medicineList, detail);
            }

            @Override
            protected void done() {
                try {
                    DialogData data = get();
                    eligibleVisits = data.visits();
                    medications = data.medications();
                    loadedDetail = data.detail();
                    populateMedicationChoices();
                    if (prescriptionId == null) {
                        for (EligiblePrescriptionVisit visit : eligibleVisits) {
                            visitCombo.addItem(visit);
                        }
                        showSelectedVisit();
                    } else {
                        showLoadedVisit();
                    }
                    if (prescriptionId != null && !prescriptionBUS.canEdit(session, loadedDetail)) {
                        setMessage("Đơn thuốc không còn đủ điều kiện chỉnh sửa.", true);
                        return;
                    }
                    if (prescriptionId == null && eligibleVisits.isEmpty()) {
                        setMessage("Không có lượt khám đang khám/chờ kết quả trong phạm vi của bạn.",
                                true);
                        return;
                    }
                    if (medications.stream().noneMatch(MedicationCatalogItem::dangSuDung)) {
                        setMessage("Danh mục không có thuốc đang sử dụng.", true);
                        return;
                    }
                    if (loadedDetail != null) {
                        directionsField.setText(loadedDetail.loiDan());
                        for (PrescriptionLineDetail line : loadedDetail.lines()) {
                            LineRow row = fromDetail(line);
                            lines.add(row);
                            appendLineToTable(row);
                        }
                        lineCountLabel.setText("03. DANH SÁCH THUỐC TRONG ĐƠN ("
                                + lines.size() + ")");
                    }
                    loading = false;
                    allowSave = true;
                    setControlsEnabled(true);
                    setMessage(prescriptionId == null
                            ? "Kê đơn chỉ tạo đơn và chi tiết; không trừ tồn kho."
                            : "Đơn nháp chưa xuất mới có thể sửa. Các dòng thuốc đã lưu không bị xóa.",
                            false);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Tải dữ liệu đơn thuốc bị gián đoạn.", exception);
                } catch (ExecutionException exception) {
                    showError("Không thể tải dữ liệu đơn thuốc.", exception.getCause());
                }
            }
        }.execute();
    }

    private void loadMedications() {
        if (loading || saving) {
            return;
        }
        setControlsEnabled(false);
        String query = medicationSearch.getText().trim();
        new SwingWorker<List<MedicationCatalogItem>, Void>() {
            @Override
            protected List<MedicationCatalogItem> doInBackground()
                    throws PrescriptionException {
                return prescriptionBUS.getMedications(session, query);
            }

            @Override
            protected void done() {
                try {
                    medications = get();
                    populateMedicationChoices();
                    setMessage(medicationCombo.getItemCount() == 0
                            ? "Không tìm thấy thuốc đang sử dụng."
                            : "Chọn thuốc và nhập liều dùng, số lượng theo đơn vị danh mục.",
                            medicationCombo.getItemCount() == 0);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Tải danh mục thuốc bị gián đoạn.", exception);
                } catch (ExecutionException exception) {
                    showError("Không thể tải danh mục thuốc.", exception.getCause());
                } finally {
                    loading = false;
                    setControlsEnabled(allowSave);
                }
            }
        }.execute();
    }

    private void populateMedicationChoices() {
        MedicationCatalogItem selected = (MedicationCatalogItem) medicationCombo.getSelectedItem();
        String selectedId = selected == null ? "" : selected.maThuoc();
        medicationCombo.removeAllItems();
        for (MedicationCatalogItem medication : medications) {
            if (medication.dangSuDung()) {
                medicationCombo.addItem(medication);
                if (medication.maThuoc().equals(selectedId)) {
                    medicationCombo.setSelectedItem(medication);
                }
            }
        }
    }

    private void addOrUpdateLine() {
        if (loading || saving || !allowSave) {
            return;
        }
        MedicationCatalogItem medication =
                (MedicationCatalogItem) medicationCombo.getSelectedItem();
        if (medication == null || !medication.dangSuDung()) {
            setMessage("Chọn thuốc đang sử dụng từ danh mục.", true);
            return;
        }
        String dose = doseField.getText().trim();
        if (dose.isEmpty() || dose.length() > 150) {
            setMessage("Liều dùng là bắt buộc (tối đa 150 ký tự).", true);
            return;
        }
        BigDecimal quantity;
        try {
            quantity = new BigDecimal(quantityField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException exception) {
            setMessage("Số lượng phải là số hợp lệ.", true);
            return;
        }
        quantity = quantity.stripTrailingZeros();
        if (quantity.signum() <= 0 || quantity.scale() > 2
                || quantity.compareTo(new BigDecimal("9999999999.99")) > 0) {
            setMessage("Số lượng phải lớn hơn 0 và tối đa 2 chữ số thập phân.", true);
            return;
        }
        LineRow updated = new LineRow(
                editingRow < 0 ? null : lines.get(editingRow).maChiTietDon(),
                medication.maThuoc(),
                medication.tenThuoc(),
                medication.hamLuong(),
                dose,
                routeField.getText().isBlank()
                        ? safeEmpty(medication.duongDungMacDinh())
                        : routeField.getText().trim(),
                frequencyField.getText().trim(),
                durationField.getText().trim(),
                quantity,
                unitField.getText().isBlank()
                        ? safeEmpty(medication.donViTinh())
                        : unitField.getText().trim(),
                instructionsField.getText().trim());
        if (!textLengthsValid(updated)) {
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            if (i != editingRow && lines.get(i).maThuoc().equals(updated.maThuoc())) {
                setMessage("Thuốc này đã có trong đơn. Chọn dòng hiện có để cập nhật.",
                        true);
                return;
            }
        }
        if (editingRow < 0) {
            lines.add(updated);
        } else {
            lines.set(editingRow, updated);
        }
        rebuildLineTable();
        clearLineEditor();
        setMessage("Đã cập nhật danh sách thuốc trong biểu mẫu.", false);
    }

    private boolean textLengthsValid(LineRow row) {
        if (row.duongDung().length() > 80 || row.tanSuat().length() > 100
                || row.thoiGianDung().length() > 100 || row.donViTinh().length() > 30
                || row.huongDan().length() > 100_000) {
            setMessage("Một trường thông tin thuốc vượt quá độ dài cho phép.", true);
            return false;
        }
        return true;
    }

    private void removeSelectedLine() {
        int selected = lineTable.getSelectedRow();
        if (selected < 0 || selected >= lines.size()) {
            return;
        }
        LineRow row = lines.get(selected);
        if (row.maChiTietDon() != null) {
            setMessage(
                    "Không xóa dòng thuốc đã lưu theo chính sách bảo toàn dữ liệu. "
                    + "Có thể chỉnh nội dung dòng hoặc thêm thuốc khác.",
                    true);
            return;
        }
        lines.remove(selected);
        rebuildLineTable();
        clearLineEditor();
        setMessage("Đã bỏ dòng thuốc chưa lưu.", false);
    }

    private void loadSelectedLine() {
        int selected = lineTable.getSelectedRow();
        if (selected < 0 || selected >= lines.size()) {
            return;
        }
        editingRow = selected;
        LineRow row = lines.get(selected);
        selectMedication(row.maThuoc());
        doseField.setText(row.lieuDung());
        routeField.setText(row.duongDung());
        frequencyField.setText(row.tanSuat());
        durationField.setText(row.thoiGianDung());
        quantityField.setText(row.soLuong().stripTrailingZeros().toPlainString());
        unitField.setText(row.donViTinh());
        instructionsField.setText(row.huongDan());
        addLineButton.setText("Cập nhật dòng");
    }

    private void selectMedication(String medicationId) {
        for (int i = 0; i < medicationCombo.getItemCount(); i++) {
            if (medicationCombo.getItemAt(i).maThuoc().equals(medicationId)) {
                medicationCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void clearLineEditor() {
        editingRow = -1;
        lineTable.clearSelection();
        doseField.setText("");
        routeField.setText("");
        frequencyField.setText("");
        durationField.setText("");
        quantityField.setText("1");
        unitField.setText("");
        instructionsField.setText("");
        addLineButton.setText("Thêm thuốc");
    }

    private void rebuildLineTable() {
        lineModel.setRowCount(0);
        for (LineRow row : lines) {
            appendLineToTable(row);
        }
        lineCountLabel.setText("03. DANH SÁCH THUỐC TRONG ĐƠN (" + lines.size() + ")");
    }

    private void appendLineToTable(LineRow row) {
        lineModel.addRow(new Object[]{
                row.maThuoc(),
                row.tenThuoc(),
                row.lieuDung(),
                safe(row.duongDung()),
                safe(row.tanSuat()),
                safe(row.thoiGianDung()),
                row.soLuong(),
                safe(row.donViTinh()),
                safe(row.huongDan())
        });
    }

    private LineRow fromDetail(PrescriptionLineDetail detail) {
        return new LineRow(
                detail.maChiTietDon(),
                detail.maThuoc(),
                detail.tenThuoc(),
                detail.hamLuong(),
                detail.lieuDung(),
                safeEmpty(detail.duongDung()),
                safeEmpty(detail.tanSuat()),
                safeEmpty(detail.thoiGianDung()),
                detail.soLuong(),
                safeEmpty(detail.donViTinh()),
                safeEmpty(detail.huongDan()));
    }

    private void showSelectedVisit() {
        EligiblePrescriptionVisit visit =
                (EligiblePrescriptionVisit) visitCombo.getSelectedItem();
        if (visit == null) {
            visitInfo.setText("Không có lượt khám phù hợp.");
            patientSummary.setText("—");
            doctorSummary.setText("—");
            recordSummary.setText("—");
            return;
        }
        visitInfo.setText("BN " + visit.maBenhNhan() + " · " + visit.tenBenhNhan()
                + " · " + date(visit.ngaySinh()) + " · " + safe(visit.gioiTinh())
                + " · BS: " + visit.tenBacSi() + " · " + safe(visit.tenChuyenKhoa())
                + " · Lượt " + visit.maLuotKham()
                + (visit.maPhieuKham() == null ? " · Chưa có phiếu khám"
                        : " · Phiếu " + visit.maPhieuKham()
                                + " (" + safe(visit.trangThaiPhieuKham()) + ")"));
        patientSummary.setText(summaryHtml(safe(visit.tenBenhNhan()),
                visit.maBenhNhan() + " · " + safe(visit.gioiTinh()) + " · " + date(visit.ngaySinh())));
        doctorSummary.setText(summaryHtml("BS. " + safe(visit.tenBacSi()),
                safe(visit.tenChuyenKhoa())));
        recordSummary.setText(summaryHtml(visit.maPhieuKham() == null
                        ? "Chưa có phiếu khám" : "PK" + visit.maPhieuKham(),
                displayStatus(visit.trangThaiPhieuKham())));
    }

    private void showLoadedVisit() {
        if (loadedDetail == null) {
            return;
        }
        visitInfo.setText("BN " + loadedDetail.maBenhNhan() + " · "
                + loadedDetail.tenBenhNhan() + " · BS: " + loadedDetail.tenBacSi()
                + " · Lượt " + loadedDetail.maLuotKham());
        patientSummary.setText(summaryHtml(safe(loadedDetail.tenBenhNhan()),
                loadedDetail.maBenhNhan() + " · " + safe(loadedDetail.gioiTinh())
                        + " · " + date(loadedDetail.ngaySinh())));
        doctorSummary.setText(summaryHtml("BS. " + safe(loadedDetail.tenBacSi()),
                safe(loadedDetail.tenChuyenKhoa())));
        recordSummary.setText(summaryHtml("PK" + loadedDetail.maDonThuoc(),
                "Trạng thái: " + displayStatus(loadedDetail.trangThai())));
    }

    private String summaryHtml(String main, String detail) {
        return "<html>" + main + "<br><font color='#778495'><small>"
                + detail + "</small></font></html>";
    }

    private String displayStatus(String status) {
        return switch (status == null ? "" : status) {
            case "DangKham" -> "Đang khám";
            case "ChoKetQua" -> "Chờ kết quả";
            case "Nhap" -> "Nháp";
            case "ChoThucHien" -> "Chờ thực hiện";
            case "DangThucHien" -> "Đang thực hiện";
            case "HoanTat" -> "Hoàn tất";
            case "DaHuy" -> "Đã hủy";
            default -> status == null || status.isBlank() ? "Chưa cập nhật" : status;
        };
    }

    private void save() {
        if (loading || saving || !allowSave) {
            return;
        }
        if (editingRow >= 0) {
            setMessage("Hãy cập nhật hoặc bỏ thay đổi của dòng đang chọn trước khi lưu.", true);
            return;
        }
        long visitId;
        if (prescriptionId == null) {
            EligiblePrescriptionVisit selected =
                    (EligiblePrescriptionVisit) visitCombo.getSelectedItem();
            if (selected == null) {
                setMessage("Hãy chọn lượt khám.", true);
                return;
            }
            visitId = selected.maLuotKham();
        } else {
            visitId = loadedDetail.maLuotKham();
        }
        List<PrescriptionLineDraft> drafts = lines.stream()
                .map(line -> new PrescriptionLineDraft(
                        line.maChiTietDon(),
                        line.maThuoc(),
                        line.lieuDung(),
                        emptyToNull(line.duongDung()),
                        emptyToNull(line.tanSuat()),
                        emptyToNull(line.thoiGianDung()),
                        line.soLuong(),
                        emptyToNull(line.donViTinh()),
                        emptyToNull(line.huongDan())))
                .toList();
        PrescriptionDraft draft = new PrescriptionDraft(
                visitId, directionsField.getText().trim(), drafts);
        saving = true;
        setControlsEnabled(false);
        setMessage("Đang lưu đơn thuốc...", false);
        new SwingWorker<Long, Void>() {
            @Override
            protected Long doInBackground() throws PrescriptionException {
                if (prescriptionId == null) {
                    return prescriptionBUS.create(session, draft);
                }
                prescriptionBUS.update(session, prescriptionId, draft);
                return prescriptionId;
            }

            @Override
            protected void done() {
                try {
                    long savedId = get();
                    onSaved.accept(savedId);
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Lưu đơn thuốc bị gián đoạn.", exception);
                } catch (ExecutionException exception) {
                    showError("Không thể lưu đơn thuốc.", exception.getCause());
                } finally {
                    saving = false;
                    if (isDisplayable()) {
                        setControlsEnabled(allowSave);
                    }
                }
            }
        }.execute();
    }

    private void setControlsEnabled(boolean enabled) {
        loading = !enabled && !saving;
        visitCombo.setEnabled(enabled && prescriptionId == null
                && !eligibleVisits.isEmpty());
        directionsField.setEditable(enabled);
        medicationSearch.setEnabled(enabled);
        medicationCombo.setEnabled(enabled);
        doseField.setEnabled(enabled);
        routeField.setEnabled(enabled);
        frequencyField.setEnabled(enabled);
        durationField.setEnabled(enabled);
        quantityField.setEnabled(enabled);
        unitField.setEnabled(enabled);
        instructionsField.setEnabled(enabled);
        addLineButton.setEnabled(enabled);
        newLineButton.setEnabled(enabled);
        editLineButton.setEnabled(enabled);
        removeLineButton.setEnabled(enabled);
        lineTable.setEnabled(enabled);
        saveButton.setEnabled(enabled && allowSave);
        cancelButton.setEnabled(!saving);
    }

    private void setMessage(String value, boolean warning) {
        message.setText(value);
        message.setForeground(warning ? new Color(170, 110, 30) : MainFrame.MUTED);
    }

    private void showError(String title, Throwable cause) {
        Throwable source = cause;
        while (source != null && source.getCause() != null
                && !(source instanceof PrescriptionException)) {
            source = source.getCause();
        }
        String detail = cause instanceof PrescriptionException
                ? cause.getMessage()
                : source != null && source.getMessage() != null
                        ? source.getMessage() : title;
        if (!(cause instanceof PrescriptionException)) {
            LOGGER.log(Level.SEVERE, title, cause);
        }
        saving = false;
        loading = false;
        setMessage(detail, true);
        setControlsEnabled(allowSave);
        JOptionPane.showMessageDialog(
                this, detail, "Kê đơn thuốc", JOptionPane.ERROR_MESSAGE);
    }

    private String date(java.time.LocalDate value) {
        return value == null ? "—" : DateTimeFormatter.ofPattern("dd/MM/yyyy").format(value);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private String safeEmpty(String value) {
        return value == null ? "" : value;
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static final class DialogContentPanel extends JPanel
            implements javax.swing.Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation,
                int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation,
                int direction) {
            return Math.max(visibleRect.height - 24, 24);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private record DialogData(
            List<EligiblePrescriptionVisit> visits,
            List<MedicationCatalogItem> medications,
            PrescriptionDetail detail) {
    }

    private record LineRow(
            Long maChiTietDon,
            String maThuoc,
            String tenThuoc,
            String hamLuong,
            String lieuDung,
            String duongDung,
            String tanSuat,
            String thoiGianDung,
            BigDecimal soLuong,
            String donViTinh,
            String huongDan) {
    }
}
