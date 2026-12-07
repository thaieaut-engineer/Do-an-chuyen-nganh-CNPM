package view;

import bus.medicalrecord.MedicalRecordException;
import bus.medicalrecord.PhieuKhamBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.LongConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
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
import model.medicalrecord.EligibleVisit;
import model.medicalrecord.MedicalRecordDetail;
import model.medicalrecord.MedicalRecordDraft;
import view.component.UIStyle;

final class MedicalRecordDialog extends JDialog {
    private static final Logger LOGGER =
            Logger.getLogger(MedicalRecordDialog.class.getName());
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AuthenticatedSession session;
    private final PhieuKhamBUS recordBUS;
    private final Long recordId;
    private final LongConsumer onSaved;
    private final JComboBox<EligibleVisit> visitSelector = new JComboBox<>();
    private final JLabel visitInfo = new JLabel(" ");
    private final JLabel message = new JLabel(" ");
    private final JTextArea reasonField = createTextArea(3);
    private final JTextArea symptomsField = createTextArea(4);
    private final JTextField bloodPressureField = new JTextField();
    private final JTextField pulseField = new JTextField();
    private final JTextField temperatureField = new JTextField();
    private final JTextField oxygenField = new JTextField();
    private final JTextField weightField = new JTextField();
    private final JTextArea clinicalField = createTextArea(4);
    private final JTextArea diagnosisField = createTextArea(4);
    private final JTextArea treatmentField = createTextArea(4);
    private final JButton saveButton = new JButton("Lưu phiếu khám");
    private final JButton cancelButton = new JButton("Hủy");
    private boolean loading = true;
    private boolean saving;
    private boolean allowSave;
    private boolean fieldsEditable;

    MedicalRecordDialog(
            java.awt.Window owner,
            AuthenticatedSession session,
            PhieuKhamBUS recordBUS,
            Long recordId,
            LongConsumer onSaved) {
        super(owner,
                recordId == null ? "Tạo phiếu khám" : "Cập nhật phiếu khám",
                ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.recordBUS = recordBUS;
        this.recordId = recordId;
        this.onSaved = onSaved;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        setMinimumSize(new Dimension(800, 560));
        setSize(900, 620);
        setLocationRelativeTo(null);
        configureEvents();
        loadData();
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(new Color(242, 246, 250));
        root.setBorder(new EmptyBorder(0, 0, 0, 0));

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(28, 30, 4, 30));

        JPanel context = new JPanel(new GridBagLayout());
        context.setOpaque(true);
        context.setBackground(Color.WHITE);
        int row = 0;
        if (recordId == null) {
            addRow(context, row++, "Lượt khám *", visitSelector);
        } else {
            addRow(context, row++, "Mã phiếu khám", readOnlyField(Long.toString(recordId)));
        }
        visitInfo.setForeground(MainFrame.MUTED);
        visitInfo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        addRow(context, row, "Bệnh nhân / bác sĩ", visitInfo);
        context.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(12, 16, 12, 16)));
        context.setBackground(Color.WHITE);
        UIStyle.comboBox(visitSelector);
        body.add(context, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(3, 2, 14, 14));
        fields.setOpaque(false);
        fields.setBorder(new EmptyBorder(0, 14, 0, 14));
        fields.add(fieldCard("Lý do khám", reasonField, 118));
        fields.add(fieldCard("Triệu chứng *", symptomsField, 118));
        fields.add(vitalsCard());
        fields.add(fieldCard("Kết quả lâm sàng *", clinicalField, 118));
        fields.add(fieldCard("Chẩn đoán *", diagnosisField, 118));
        fields.add(fieldCard("Hướng điều trị", treatmentField, 118));
        JScrollPane formScroll = new JScrollPane(fields,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(null);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        formScroll.getViewport().setOpaque(false);
        body.add(formScroll, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        message.setForeground(MainFrame.MUTED);
        message.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, MainFrame.BORDER),
                new EmptyBorder(10, 30, 12, 30)));
        footer.add(message, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        cancelButton.addActionListener(event -> dispose());
        UIStyle.secondaryButton(cancelButton);
        UIStyle.primaryButton(saveButton);
        saveButton.addActionListener(event -> save());
        buttons.add(cancelButton);
        buttons.add(saveButton);
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(saveButton);
        setFieldsEditable(false);
        setSaveEnabled(false);
        return root;
    }

    private JPanel fieldCard(String title, JTextArea field, int height) {
        JPanel card = new JPanel(new BorderLayout(0, 7));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(10, 12, 10, 12)));
        JLabel label = new JLabel(title);
        label.setForeground(MainFrame.TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        UIStyle.textArea(field);
        JScrollPane scroll = new JScrollPane(field);
        scroll.setBorder(null);
        scroll.setPreferredSize(new Dimension(0, height));
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        card.add(label, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel vitalsCard() {
        JPanel card = new JPanel(new BorderLayout(0, 7));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(10, 12, 10, 12)));
        JLabel title = new JLabel("Dấu hiệu sinh tồn");
        title.setForeground(MainFrame.TEXT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 12));
        JPanel values = new JPanel(new GridLayout(1, 5, 8, 0));
        values.setOpaque(false);
        values.add(vitalField("Huyết áp", bloodPressureField, "mmHg"));
        values.add(vitalField("Mạch", pulseField, "lần/phút"));
        values.add(vitalField("Nhiệt độ", temperatureField, "°C"));
        values.add(vitalField("SpO₂", oxygenField, "%"));
        values.add(vitalField("Cân nặng", weightField, "kg"));
        card.add(title, BorderLayout.NORTH);
        card.add(values, BorderLayout.CENTER);
        return card;
    }

    private JPanel vitalField(String label, JTextField field, String unit) {
        JPanel panel = new JPanel(new BorderLayout(0, 3));
        panel.setOpaque(false);
        JLabel name = new JLabel(label);
        name.setForeground(MainFrame.MUTED);
        name.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        UIStyle.field(field);
        field.setPreferredSize(new Dimension(0, 34));
        JLabel suffix = new JLabel(unit);
        suffix.setForeground(MainFrame.MUTED);
        suffix.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        panel.add(name, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        panel.add(suffix, BorderLayout.SOUTH);
        return panel;
    }

    private void configureEvents() {
        visitSelector.addActionListener(event -> {
            if (!loading) {
                showSelectedVisit();
                updateSaveState();
            }
        });
    }

    private void loadData() {
        setBusy(true, recordId == null
                ? "Đang tải lượt khám đủ điều kiện..." : "Đang tải phiếu khám...");
        if (recordId == null) {
            new SwingWorker<List<EligibleVisit>, Void>() {
                @Override
                protected List<EligibleVisit> doInBackground() throws MedicalRecordException {
                    return recordBUS.getEligibleVisits(session);
                }

                @Override
                protected void done() {
                    try {
                        List<EligibleVisit> visits = get();
                        loading = true;
                        for (EligibleVisit visit : visits) {
                            visitSelector.addItem(visit);
                        }
                        loading = false;
                        showSelectedVisit();
                        if (visits.isEmpty()) {
                            setBusy(false,
                                    "Không có lượt khám đang khám/chờ kết quả chưa lập phiếu.");
                            message.setForeground(new Color(170, 110, 30));
                        } else {
                            allowSave = true;
                            setFieldsEditable(true);
                            setBusy(false, "Phiếu khám sẽ liên kết với bác sĩ phụ trách lượt khám.");
                        }
                        updateSaveState();
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        showError("Tải lượt khám bị gián đoạn.", exception);
                    } catch (ExecutionException exception) {
                        showError("Không thể tải lượt khám đủ điều kiện.", exception.getCause());
                    }
                }
            }.execute();
        } else {
            new SwingWorker<MedicalRecordDetail, Void>() {
                @Override
                protected MedicalRecordDetail doInBackground() throws MedicalRecordException {
                    return recordBUS.getById(session, recordId);
                }

                @Override
                protected void done() {
                    try {
                        MedicalRecordDetail detail = get();
                        loadedDetail = detail;
                        populate(detail);
                        boolean editable = recordBUS.canEdit(session, detail);
                        setFieldsEditable(editable);
                        if (editable) {
                            setBusy(false, "Đang chỉnh sửa phiếu nháp.");
                        } else {
                            setBusy(false,
                                    "Phiếu đã ký/hoàn tất/khóa hoặc lượt khám không còn cho phép chỉnh sửa.");
                            message.setForeground(new Color(170, 110, 30));
                        }
                        allowSave = editable;
                        updateSaveState();
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        showError("Tải phiếu khám bị gián đoạn.", exception);
                    } catch (ExecutionException exception) {
                        showError("Không thể tải phiếu khám.", exception.getCause());
                    }
                }
            }.execute();
        }
    }

    private void populate(MedicalRecordDetail detail) {
        visitInfo.setText("Lượt " + detail.maLuotKham()
                + " · " + detail.maBenhNhan() + " — " + detail.tenBenhNhan()
                + " · Bác sĩ: " + detail.tenBacSi()
                + " · " + safe(detail.tenChuyenKhoa())
                + " · Tiếp nhận: " + format(detail.thoiGianTiepNhan())
                + " · Trạng thái phiếu: " + statusLabel(detail.trangThaiPhieu()));
        reasonField.setText(detail.lyDoKham());
        symptomsField.setText(detail.trieuChung());
        populateVitals(detail.dauHieuSinhTon());
        clinicalField.setText(detail.ketQuaLamSang());
        diagnosisField.setText(detail.chanDoan());
        treatmentField.setText(detail.huongDieuTri());
    }

    private void showSelectedVisit() {
        EligibleVisit visit = (EligibleVisit) visitSelector.getSelectedItem();
        if (visit == null) {
            visitInfo.setText("Không có lượt khám đủ điều kiện.");
            reasonField.setText("");
            return;
        }
        reasonField.setText(visit.lyDoKham() == null ? "" : visit.lyDoKham());
        visitInfo.setText(visit.maBenhNhan() + " — " + visit.tenBenhNhan()
                + " · Bác sĩ: " + visit.tenBacSi()
                + " · " + safe(visit.tenChuyenKhoa())
                + " · Tiếp nhận: " + format(visit.thoiGianTiepNhan()));
    }

    private void save() {
        if (saving || loading || !allowSave) {
            return;
        }
        long visitId;
        if (recordId == null) {
            EligibleVisit selected = (EligibleVisit) visitSelector.getSelectedItem();
            if (selected == null) {
                setBusy(false, "Hãy chọn lượt khám đủ điều kiện.");
                return;
            }
            visitId = selected.maLuotKham();
        } else {
            saveExistingRecord();
            return;
        }
        MedicalRecordDraft draft = currentDraft(visitId);
        saving = true;
        setBusy(true, "Đang lưu phiếu khám...");
        new SwingWorker<Long, Void>() {
            @Override
            protected Long doInBackground() throws MedicalRecordException {
                return recordBUS.create(session, draft);
            }

            @Override
            protected void done() {
                try {
                    long savedId = get();
                    onSaved.accept(savedId);
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Lưu phiếu khám bị gián đoạn.", exception);
                } catch (ExecutionException exception) {
                    showError("Không thể tạo phiếu khám.", exception.getCause());
                } finally {
                    saving = false;
                    if (isDisplayable()) {
                        setFieldsEditable(allowSave);
                        updateSaveState();
                    }
                }
            }
        }.execute();
    }

    private void saveExistingRecord() {
        MedicalRecordDetail detail = loadedDetail;
        if (detail == null) {
            setBusy(false, "Chưa tải được thông tin lượt khám liên kết.");
            return;
        }
        MedicalRecordDraft draft = currentDraft(detail.maLuotKham());
        saving = true;
        setBusy(true, "Đang cập nhật phiếu khám...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws MedicalRecordException {
                recordBUS.update(session, recordId, draft);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    onSaved.accept(recordId);
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Cập nhật phiếu khám bị gián đoạn.", exception);
                } catch (ExecutionException exception) {
                    showError("Không thể cập nhật phiếu khám.", exception.getCause());
                } finally {
                    saving = false;
                    if (isDisplayable()) {
                        setFieldsEditable(allowSave);
                        updateSaveState();
                    }
                }
            }
        }.execute();
    }

    private MedicalRecordDetail loadedDetail;

    private MedicalRecordDraft currentDraft(long visitId) {
        return new MedicalRecordDraft(
                visitId,
                reasonField.getText().trim(),
                symptomsField.getText().trim(),
                currentVitals(),
                clinicalField.getText().trim(),
                diagnosisField.getText().trim(),
                treatmentField.getText().trim());
    }

    private void setFieldsEditable(boolean editable) {
        fieldsEditable = editable;
        boolean enabled = editable && !loading && !saving;
        reasonField.setEditable(enabled);
        symptomsField.setEditable(enabled);
        bloodPressureField.setEditable(enabled);
        pulseField.setEditable(enabled);
        temperatureField.setEditable(enabled);
        oxygenField.setEditable(enabled);
        weightField.setEditable(enabled);
        clinicalField.setEditable(enabled);
        diagnosisField.setEditable(enabled);
        treatmentField.setEditable(enabled);
    }

    private void addRow(JPanel form, int row, String title, java.awt.Component field) {
        JLabel label = new JLabel(title);
        label.setForeground(MainFrame.TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.NORTHWEST;
        labelConstraints.insets = new Insets(8, 0, 8, 12);
        form.add(label, labelConstraints);

        if (field instanceof JComboBox<?> comboBox) {
            comboBox.setPreferredSize(new Dimension(0, 36));
        }
        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.anchor = GridBagConstraints.NORTHWEST;
        fieldConstraints.insets = new Insets(5, 0, 5, 0);
        if (field instanceof JScrollPane) {
            fieldConstraints.weighty = 1;
        }
        form.add(field, fieldConstraints);
    }

    private JTextArea createTextArea(int rows) {
        JTextArea area = new JTextArea(rows, 30);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(7, 8, 7, 8)));
        return area;
    }

    private JTextField readOnlyField(String value) {
        JTextField field = new JTextField(value);
        field.setEditable(false);
        field.setBackground(new Color(248, 250, 252));
        return field;
    }

    private String currentVitals() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("Huyết áp", bloodPressureField.getText().trim());
        values.put("Mạch", pulseField.getText().trim());
        values.put("Nhiệt độ", temperatureField.getText().trim());
        values.put("SpO₂", oxygenField.getText().trim());
        values.put("Cân nặng", weightField.getText().trim());
        return values.entrySet().stream()
                .filter(entry -> !entry.getValue().isBlank())
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .reduce((left, right) -> left + "; " + right)
                .orElse("");
    }

    private void populateVitals(String raw) {
        bloodPressureField.setText(vitalValue(raw, "Huyết áp"));
        pulseField.setText(vitalValue(raw, "Mạch"));
        temperatureField.setText(vitalValue(raw, "Nhiệt độ"));
        String oxygen = vitalValue(raw, "SpO₂");
        if (oxygen.equals("—")) {
            oxygen = vitalValue(raw, "SpO2");
        }
        oxygenField.setText(oxygen);
        weightField.setText(vitalValue(raw, "Cân nặng"));
    }

    private String vitalValue(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String regex = java.util.regex.Pattern.quote(label)
                + "\\s*[:=]\\s*([^,;\\n|]+)";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(
                regex, java.util.regex.Pattern.CASE_INSENSITIVE).matcher(raw);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private void setBusy(boolean busy, String text) {
        this.loading = busy && text.startsWith("Đang tải");
        message.setText(text);
        if (text.startsWith("Đang tải") || text.startsWith("Đang lưu")
                || text.startsWith("Đang cập nhật")) {
            message.setForeground(MainFrame.MUTED);
        }
        if (recordId == null) {
            visitSelector.setEnabled(!busy && visitSelector.getItemCount() > 0);
        }
        setFieldsEditable(fieldsEditable);
        cancelButton.setEnabled(!busy);
        updateSaveState();
    }

    private void setSaveEnabled(boolean enabled) {
        saveButton.setEnabled(enabled && !saving && !loading);
    }

    private void updateSaveState() {
        boolean hasVisit = recordId != null || visitSelector.getSelectedItem() != null;
        setSaveEnabled(allowSave && hasVisit && !loading && !saving);
    }

    private void showError(String text, Throwable cause) {
        Throwable source = cause;
        while (source != null && source.getCause() != null
                && !(source instanceof MedicalRecordException)) {
            source = source.getCause();
        }
        String detail = cause instanceof MedicalRecordException
                ? cause.getMessage()
                : source != null && source.getMessage() != null ? source.getMessage() : text;
        message.setForeground(new Color(190, 62, 62));
        message.setText(detail);
        if (!(cause instanceof MedicalRecordException)) {
            LOGGER.log(Level.SEVERE, text, cause);
        }
        saving = false;
        loading = false;
        setFieldsEditable(allowSave);
        cancelButton.setEnabled(true);
        if (recordId == null) {
            visitSelector.setEnabled(visitSelector.getItemCount() > 0);
        }
        updateSaveState();
        JOptionPane.showMessageDialog(this, detail, "Phiếu khám", JOptionPane.ERROR_MESSAGE);
    }

    private String format(java.time.LocalDateTime value) {
        return value == null ? "—" : DATE_TIME.format(value);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "Nhap" -> "Nháp";
            case "HoanTat" -> "Hoàn tất";
            case "DaKy" -> "Đã ký";
            case "DaKhoa" -> "Đã khóa";
            default -> status == null || status.isBlank() ? "—" : status;
        };
    }
}
