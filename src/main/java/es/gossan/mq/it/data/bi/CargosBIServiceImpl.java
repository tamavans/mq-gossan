package es.gossan.mq.it.data.bi;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.bi.facturacion.CargosBIDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("cargosBIService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class CargosBIServiceImpl extends AdapterBeGossanRestService<CargosBIDTO> implements CargosBIService {

    /**
     * 
     */
    private static final long serialVersionUID = 5582213434400224032L;

    public CargosBIServiceImpl() {
        super(BEURI.BI.CONTROLLER_BI_CARGOS, CargosBIDTO.class, CargosBIDTO[].class);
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
