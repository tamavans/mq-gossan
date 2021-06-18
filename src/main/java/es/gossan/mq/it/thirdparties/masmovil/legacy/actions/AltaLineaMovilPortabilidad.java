package es.gossan.mq.it.thirdparties.masmovil.legacy.actions;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.it.telefonia.movil.ClienteTelfoniaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.LineaTelefonicaDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Deprecated
public interface AltaLineaMovilPortabilidad {

    LineaTelefonicaDTO crear(ClienteTelfoniaDTO cliente, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException;
}
