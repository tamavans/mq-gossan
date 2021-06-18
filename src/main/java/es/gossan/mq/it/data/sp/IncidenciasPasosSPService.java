package es.gossan.mq.it.data.sp;

import es.gossan.common.dto.app.sp.incidencias.IncidenciasPasosSPDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface IncidenciasPasosSPService extends BeGossanBasicService<IncidenciasPasosSPDTO> {

    void anvanzarIncidenciaTrabajo(IncidenciasPasosSPDTO dto) throws DataErrorException;

}
