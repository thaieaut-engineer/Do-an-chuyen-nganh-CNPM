package model.report;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** Immutable tabular report data shared by PDF, Excel and print exporters. */
public record ReportDocument(
        String title,
        String fileStem,
        String exportedBy,
        LocalDateTime exportedAt,
        List<String> columns,
        List<List<Object>> rows) {

    public ReportDocument {
        title = Objects.requireNonNullElse(title, "Báo cáo");
        fileStem = Objects.requireNonNullElse(fileStem, "bao-cao");
        exportedBy = Objects.requireNonNullElse(exportedBy, "");
        exportedAt = Objects.requireNonNullElse(exportedAt, LocalDateTime.now());
        columns = List.copyOf(Objects.requireNonNullElse(columns, List.of()));
        rows = rows == null ? List.of() : rows.stream().map(row -> List.copyOf(row)).toList();
        for (List<Object> row : rows) {
            if (row.size() != columns.size()) {
                throw new IllegalArgumentException("Số cột của dữ liệu báo cáo không khớp tiêu đề.");
            }
        }
    }
}
