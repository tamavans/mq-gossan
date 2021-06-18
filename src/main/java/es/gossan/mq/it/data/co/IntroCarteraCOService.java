package es.gossan.mq.it.data.co;

import java.util.List;

import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.dto.app.sp.incidencias.IncidenciasSPDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface IntroCarteraCOService extends BeGossanBasicService<IntroCarteraCODTO> {

    List<Double> obtenerImporteIncidencia(IncidenciasSPDTO dto) throws DataErrorException, DataRuleException;

}
