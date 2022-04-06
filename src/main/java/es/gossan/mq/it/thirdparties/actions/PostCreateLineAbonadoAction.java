package es.gossan.mq.it.thirdparties.actions;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface PostCreateLineAbonadoAction {

    void configure(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException;

    void rejected(AbonadosCCDTO abonado, String detail) throws DataRuleException, DataErrorException;
}
