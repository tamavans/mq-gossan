package es.gossan.mq.it.thirdparties.actions.ftth;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface PostAltaFtthNuevaAction {

    void configure(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException;
}
