package es.gossan.mq.it.data.cc;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("tipoIdentificadorCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class TipoIdentificadorCCServiceImpl extends AdapterBeGossanRestService<TipoIdentificadorCCDTO> implements TipoIdentificadorCCService {

    /**
     * 
     */
    private static final long serialVersionUID = -3577831561859510464L;

    public TipoIdentificadorCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_TIPOIDENTIFICADOR, TipoIdentificadorCCDTO.class, TipoIdentificadorCCDTO[].class);
    }

    @Override
    public boolean isCacheEnabled() {
        return true;
    }

    @Override
    public long maxTimeAlive() {
        return 1000 * 60 * 10; // 10 minutos
    }
}
