package switchskillbackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import switchskillbackend.config.AuthFilter;

final class ControllerSupport {

    private ControllerSupport() {
    }

    static int getAuthUserId(HttpServletRequest request) {
        Object attr = request.getAttribute(AuthFilter.ATTR_AUTH_USER_ID);
        if (attr instanceof Integer id && id > 0) {
            return id;
        }
        throw new SecurityException("Usuário não autenticado.");
    }
}
