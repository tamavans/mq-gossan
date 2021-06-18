package es.gossan.mq.it.thirdparties.masmovil.legacy.actions;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface MasMovilPostCreateLineAbonadoAction {

    void configure(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException;
}
