package es.gossan.mq.it.data.bi;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.bi.facturacion.NumSerieBIDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("numSerieBIService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class NumSerieBIServiceImpl extends AdapterBeGossanRestService<NumSerieBIDTO> implements NumSerieBIService {

    /**
     * 
     */
    private static final long serialVersionUID = 5582213434400224032L;

    public NumSerieBIServiceImpl() {
        super(BEURI.BI.CONTROLLER_BI_NUM_SERIE, NumSerieBIDTO.class, NumSerieBIDTO[].class);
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
