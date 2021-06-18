package es.gossan.mq.core;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.mq.app.sec.dto.GossanUser;

public enum Context {
    app;

    /**
     * 
     * @return Devuelve el usuario autenticado. Si no existe devuelve null.
     */
    public GossanUser getUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof GossanUser) {
            return (GossanUser) authentication.getPrincipal();
        }
        return null;
    }

    public ConnectionProfile getProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof GossanUser) {
            GossanUser gosuser = (GossanUser) authentication.getPrincipal();
            if (gosuser != null) {
                return gosuser.getConnectionProfile();
            }
        }
        return null;
    }

}
