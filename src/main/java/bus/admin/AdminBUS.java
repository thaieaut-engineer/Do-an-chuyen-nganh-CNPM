package bus.admin;

import bus.auth.AuthorizationBUS;
import dao.admin.AdminDAO;
import java.util.List;
import java.util.Set;
import model.auth.AuthenticatedSession;
import model.auth.Quyen;
import model.auth.VaiTro;

/** Nghiệp vụ tra cứu các phân hệ quản trị hệ thống. */
public final class AdminBUS {
    private final AdminDAO dao;
    private final AuthorizationBUS authorization;

    public AdminBUS() {
        this(new AdminDAO(), new AuthorizationBUS());
    }

    AdminBUS(AdminDAO dao, AuthorizationBUS authorization) {
        this.dao = dao;
        this.authorization = authorization;
    }

    public AdminDAO.Result search(AuthenticatedSession session, String module, String keyword) {
        if (module == null || module.isBlank()) {
            throw new AdminException("Phân hệ quản trị không hợp lệ.");
        }
        try {
            authorization.requirePageAccess(session, module);
        } catch (SecurityException exception) {
            throw new AdminException(exception.getMessage(), exception);
        }

        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        if (normalizedKeyword.length() > 120) {
            throw new AdminException("Từ khóa tìm kiếm không được vượt quá 120 ký tự.");
        }
        try {
            return dao.find(module, normalizedKeyword);
        } catch (RuntimeException exception) {
            throw new AdminException("Không thể tải dữ liệu quản trị.", exception);
        }
    }
    public List<Quyen> allPermissions(AuthenticatedSession session) {
        requirePermissionManagement(session);
        return dao.allPermissions();
    }

    public Set<String> rolePermissions(AuthenticatedSession session, String roleId) {
        requirePermissionManagement(session);
        return dao.rolePermissions(roleId);
    }

    public void replaceRolePermissions(AuthenticatedSession session, String roleId, Set<String> permissionIds) {
        requirePermissionManagement(session);
        if (roleId == null || roleId.isBlank()) throw new AdminException("Vai trò không hợp lệ.");
        dao.replaceRolePermissions(roleId, permissionIds == null ? Set.of() : Set.copyOf(permissionIds));
    }

    public VaiTro role(AuthenticatedSession session, String roleId) {
        requirePermissionManagement(session);
        return dao.role(roleId);
    }

    public void saveRole(AuthenticatedSession session, VaiTro role) {
        requirePermissionManagement(session);
        if (role == null || role.getMaVaiTro() == null || role.getMaVaiTro().isBlank() || role.getTenVaiTro() == null || role.getTenVaiTro().isBlank()) {
            throw new AdminException("Mã vai trò và tên vai trò là bắt buộc.");
        }
        if ("VT-ADMIN".equals(role.getMaVaiTro()) && "NgungHoatDong".equals(role.getTrangThai())) {
            throw new AdminException("Không thể ngừng hoạt động vai trò quản trị hệ thống.");
        }
        dao.saveRole(role);
    }

    public void deactivateRole(AuthenticatedSession session, String roleId) {
        requirePermissionManagement(session);
        if ("VT-ADMIN".equals(roleId)) throw new AdminException("Không thể ngừng hoạt động vai trò quản trị hệ thống.");
        dao.deactivateRole(roleId);
    }

    private void requirePermissionManagement(AuthenticatedSession session) {
        try { authorization.requirePermission(session, "TAIKHOAN_QUANLY"); }
        catch (SecurityException exception) { throw new AdminException(exception.getMessage(), exception); }
    }
}
