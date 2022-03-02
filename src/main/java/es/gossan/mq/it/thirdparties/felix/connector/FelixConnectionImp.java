package es.gossan.mq.it.thirdparties.felix.connector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.ge.direccion.DireccionCCDTO;
import es.gossan.common.dto.app.pr.FelixPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.FelixPRService;

public class FelixConnectionImp implements FelixConnection {

    /**
     * 
     */
    private static final long serialVersionUID = 6755064862970187909L;

    private static final String TOKEN_CACHE_SEPARTAOR = ":";
    private static final int ACTIVE = 1;

    private FelixPRService felixPRService;

    private Map<String, FelixPRDTO> cache = null;
    private FelixPRDTO felixDefaultGSParam = null;

    private String url;
    private String token;
    private int share;
    private String perfil;

    public FelixConnectionImp(FelixPRService felixPRService, String url, String token, int share, String perfil) {
        cache = new HashMap<>();

        this.felixPRService = felixPRService;
        this.url = url;
        this.token = token;
        this.share = share;
        this.perfil = perfil;
    }

    private String keyFromCache(DireccionCCDTO direccion) {
        return new StringBuilder(direccion.getCodPostal()).append(TOKEN_CACHE_SEPARTAOR).append(String.valueOf(direccion.getLocalidad().getId()))
                .toString();
    }

    private FelixPRDTO getFromCache(DireccionCCDTO direccion) {
        return cache.get(keyFromCache(direccion));
    }

    private void putInCache(DireccionCCDTO direccion, FelixPRDTO conn) {
        cache.put(keyFromCache(direccion), conn);
    }

    private FelixPRDTO createConnCPLoc(DireccionCCDTO direccion) throws DataRuleException, DataErrorException {
        FelixPRDTO conn = null;

        FelixPRDTO filtro = new FelixPRDTO();
        filtro.setDireccion(direccion);
        List<FelixPRDTO> list = felixPRService.find(filtro);
        if (list != null && !list.isEmpty()) {
            conn = list.get(0);
        }

        if (conn != null && conn.getCompartido() != null && conn.getCompartido().intValue() == ACTIVE && StringUtils.isBlank(conn.getPerfil())) {
            throw new IllegalArgumentException("FELIX_SHARE NO PROFILE DEF");
        }

        return conn;
    }

    private FelixPRDTO createConnPRDefault() throws DataErrorException, DataRuleException {
        FelixPRDTO conn = null;

        FelixPRDTO filtro = new FelixPRDTO();
        filtro.setIndDefecto(ACTIVE);
        List<FelixPRDTO> list = felixPRService.find(filtro);
        if (list != null && !list.isEmpty()) {
            conn = list.get(0);
        }

        if (conn != null && conn.getCompartido() != null && conn.getCompartido().intValue() == ACTIVE && StringUtils.isBlank(conn.getPerfil())) {
            throw new IllegalArgumentException("FELIX_SHARE NO PROFILE DEF");
        }

        return conn;
    }

    private FelixPRDTO getDefaultConnectionGSParam() throws DataErrorException {
        if (felixDefaultGSParam == null) {

            felixDefaultGSParam = new FelixPRDTO();
            felixDefaultGSParam.setUrl(url);
            felixDefaultGSParam.setToken(token);
            felixDefaultGSParam.setCompartido(share);
            felixDefaultGSParam.setPerfil(perfil);

            if (felixDefaultGSParam.getCompartido() != null && felixDefaultGSParam.getCompartido().intValue() == ACTIVE
                    && StringUtils.isBlank(felixDefaultGSParam.getPerfil())) {
                throw new IllegalArgumentException("FELIX_SHARE NO PROFILE DEF");
            }
        }
        return felixDefaultGSParam;
    }

    @Override
    public FelixPRDTO getConnection(DireccionCCDTO direccion) throws DataErrorException, DataRuleException {
        FelixPRDTO conn = getFromCache(direccion);
        if (conn == null) {
            conn = createConnCPLoc(direccion);
            if (conn != null) {
                putInCache(direccion, conn);
            } else {
                conn = createConnPRDefault();
                if (conn == null) {
                    conn = getConnection();
                }
            }
        }
        return conn;
    }

    @Override
    public FelixPRDTO getConnection() throws DataErrorException {
        FelixPRDTO conn = getDefaultConnectionGSParam();
        if (conn.getCompartido() != null && conn.getCompartido().intValue() == ACTIVE && StringUtils.isBlank(conn.getPerfil())) {
            throw new IllegalArgumentException("FELIX_SHARE NO PROFILE DEF");
        }
        return conn;
    }

    @Override
    public boolean isShareConn(FelixPRDTO conn) {
        return conn.getCompartido() != null && conn.getCompartido().intValue() == ACTIVE && !StringUtils.isBlank(conn.getPerfil());
    }

}
