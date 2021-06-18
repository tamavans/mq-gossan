package es.gossan.mq.it.data.cc;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("abonadoServicioCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AbonadoServicioCCServiceImpl extends AdapterBeGossanRestService<AbonadoServicioCCDTO> implements AbonadoServicioCCService {

    /**
     * 
     */
    private static final long serialVersionUID = 2219386139004084968L;

    public AbonadoServicioCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_ABONADOSERVICIO, AbonadoServicioCCDTO.class, AbonadoServicioCCDTO[].class);
    }
}
