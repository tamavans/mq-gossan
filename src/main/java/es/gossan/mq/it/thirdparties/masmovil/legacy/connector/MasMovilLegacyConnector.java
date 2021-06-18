package es.gossan.mq.it.thirdparties.masmovil.legacy.connector;

import java.util.List;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.it.telefonia.movil.ClienteTelfoniaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.CodDescDTO;
import es.gossan.common.dto.app.it.telefonia.movil.LineaTelefonicaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.TarifaTelefoniaDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface MasMovilLegacyConnector {
    ClienteTelfoniaDTO createCustomer(ClienteCCDTO cliente) throws DataRuleException, DataErrorException;

    void updateCustomer(String refCliente, ClienteCCDTO cliente) throws DataRuleException, DataErrorException;

    List<ClienteTelfoniaDTO> findCustomer(ClienteCCDTO cliente) throws DataRuleException, DataErrorException;

    List<LineaTelefonicaDTO> findLine(LineaTelefonicaDTO dto) throws DataRuleException, DataErrorException;

    void deleteCustomer(String refCliente) throws DataRuleException, DataErrorException;

    List<TarifaTelefoniaDTO> productos(String refCliente, boolean portabilidad) throws DataRuleException, DataErrorException;

    List<LineaTelefonicaDTO> lineas(String refCliente) throws DataRuleException, DataErrorException;

    void createNewLine(LineaTelefonicaDTO linea) throws DataRuleException, DataErrorException;

    void updateLine(LineaTelefonicaDTO linea) throws DataRuleException, DataErrorException;

    String createPortLine(LineaTelefonicaDTO linea) throws DataRuleException, DataErrorException;

    List<CodDescDTO> listadoOperadores(String refClientes) throws DataRuleException, DataErrorException;

    List<LineaTelefonicaDTO> consultaPortabilidades(LineaTelefonicaDTO dto) throws DataRuleException, DataErrorException;

    LineaTelefonicaDTO consultaDetallePortabilidades(String contrato) throws DataRuleException, DataErrorException;

}
