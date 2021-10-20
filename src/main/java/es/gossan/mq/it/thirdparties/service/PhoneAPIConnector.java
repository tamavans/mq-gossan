package es.gossan.mq.it.thirdparties.service;

import java.util.List;
import java.util.Optional;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.model.LineInfo;

public interface PhoneAPIConnector {

    Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException;

    boolean existsCustomerId(ClienteCCDTO customer) throws DataErrorException;

    String createCustomer(ClienteCCDTO customer) throws DataErrorException;

    boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException;

    boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException;

    Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException;

    Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException;

    Optional<LineInfo> statusLine(LineInfo filter) throws DataErrorException;

    void updateLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException;

    void changeHolder(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException;
}
