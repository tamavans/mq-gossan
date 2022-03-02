package es.gossan.mq.it.data.cc;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("direccionClienteCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class DireccionClienteCCServiceImpl extends AdapterBeGossanRestService<DireccionClienteCCDTO> implements DireccionClienteCCService {

    /**
     * 
     */
    private static final long serialVersionUID = 4298415340206443685L;

    public DireccionClienteCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_DIRECCIONCLIENTE, DireccionClienteCCDTO.class, DireccionClienteCCDTO[].class);
    }

    @Override
    public boolean isCacheEnabled() {
        return true;
    }

    @Override
    public long maxTimeAlive() {
        return 1000 * 60 * 5; // 5 minutos
    }
}
