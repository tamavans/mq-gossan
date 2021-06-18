package es.gossan.mq.it.thirdparties.actions;

import java.util.List;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface AbonadoServiceLocator {
    List<AbonadoServicioCCDTO> acquireServices(AbonadosCCDTO abonado) throws DataErrorException;
}
