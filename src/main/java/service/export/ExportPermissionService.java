package service.export;

import model.auth.AuthenticatedSession;

/** Centralizes the business-layer permission check for document exports. */
public final class ExportPermissionService {
    public void require(AuthenticatedSession session, String permissionCode) {
        if (session == null || !session.isActive() || permissionCode == null
                || !session.hasPermission(permissionCode)) {
            throw new SecurityException("Bạn không có quyền xuất tài liệu này.");
        }
    }
}
