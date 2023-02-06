package es.gossan.mq.it.data.cc;

import java.util.List;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface AbonadosCCService extends BeGossanBasicService<AbonadosCCDTO> {

    AbonadosCCDTO getMinimalById(AbonadosCCDTO dto) throws DataRuleException, DataErrorException;

    List<AbonadoServicioCCDTO> serviciosVigentesObligatoriosYOpcionales(AbonadosCCDTO dto) throws DataErrorException;

    List<AbonadosCCDTO> getMinimalByFather(Long fatherId) throws DataRuleException, DataErrorException;

    List<Long> obtenerTodoServiciosOpcionales(AbonadosCCDTO dto) throws DataErrorException;

    List<AbonadosCCDTO> findBasic(AbonadosCCDTO criteria) throws DataRuleException, DataErrorException;

    AbonadosCCDTO findByIdWithDependencies(AbonadosCCDTO dto) throws DataRuleException, DataErrorException;

    List<AbonadosCCDTO> getChilds(AbonadosCCDTO dto) throws DataRuleException, DataErrorException;

    List<AbonadosCCDTO> obtenerHistoricoAbonado(AbonadosCCDTO dto) throws DataRuleException, DataErrorException;

    void bajaAbonado(AbonadosCCDTO dto) throws DataRuleException, DataErrorException;

    void anularBajaAbonado(AbonadosCCDTO dto) throws DataRuleException, DataErrorException;

    void rehabilitarAbonado(AbonadosCCDTO dto) throws DataRuleException, DataErrorException;
}
