package es.gossan.mq.it.data.bi;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.bi.facturacion.ClientesBIDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("clientesBIService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ClientesBIServiceImpl extends AdapterBeGossanRestService<ClientesBIDTO> implements ClientesBIService {

    /**
     * 
     */
    private static final long serialVersionUID = -4907339676353605021L;

    public ClientesBIServiceImpl() {
        super(BEURI.BI.CONTROLLER_BI_CLIENTES, ClientesBIDTO.class, ClientesBIDTO[].class);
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
