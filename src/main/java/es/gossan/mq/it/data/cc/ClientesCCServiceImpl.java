package es.gossan.mq.it.data.cc;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("clientesCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ClientesCCServiceImpl extends AdapterBeGossanRestService<ClienteCCDTO> implements ClientesCCService {

    /**
     * 
     */
    private static final long serialVersionUID = -3768015057396486836L;

    public ClientesCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_CLIENTE, ClienteCCDTO.class, ClienteCCDTO[].class);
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
