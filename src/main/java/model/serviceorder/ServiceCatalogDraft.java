package model.serviceorder;

import java.math.BigDecimal;

public record ServiceCatalogDraft(
        String maDichVu,
        String tenDichVu,
        String loaiDichVu,
        String donViTinh,
        String moTa,
        String trangThai,
        BigDecimal donGia) {
}
