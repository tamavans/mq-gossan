package es.gossan.mq.it.thirdparties.masmovil.legacy.actions;

import java.util.List;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

@Deprecated
public interface MasMovilAbonadoServiceLocator {
    List<AbonadoServicioCCDTO> acquireServices(AbonadosCCDTO abonado) throws DataErrorException;
}
