package es.gossan.mq.it.thirdparties.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.RelaunchMessageException;
import es.gossan.mq.it.thirdparties.model.LineInfo;

public abstract class PhoneAPIConnector {

    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    protected void addCustomerAtributo(ClienteCCDTO cliente, long atributoId, String atributoValue) throws DataErrorException {
        try {
            ClienteAtributoCCDTO attrCustomerExternalId = new ClienteAtributoCCDTO(cliente);
            attrCustomerExternalId.setAtributo(new AtributosDTO(atributoId));
            attrCustomerExternalId.setValue(atributoValue);
            cliente.addAtribute(attrCustomerExternalId);

            if (cliente.getId() != null) {
                clienteAtributoCCService.persistir(attrCustomerExternalId);
            }
        } catch (DataRuleException | DataErrorException e) {
            throw new DataErrorException(e);
        }
    }

    public abstract Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException;

    public abstract boolean existsCustomerId(ClienteCCDTO customer) throws DataErrorException;

    public abstract String createCustomer(ClienteCCDTO customer) throws DataErrorException;

    public abstract boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException;

    public abstract boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException;

    public abstract Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException, RelaunchMessageException;

    public abstract Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataErrorException, RelaunchMessageException, DataRuleException;

    public abstract Optional<LineInfo> statusLine(LineInfo filter) throws DataErrorException;

    public abstract void updateLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException;

    public abstract void changeCustomer(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException;

    public abstract void setRiskLimit(AbonadosCCDTO abonado) throws DataErrorException;
}
