package es.gossan.mq.it.thirdparties.service;

import java.util.List;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface TVAPIService {

    String createCustomer(ClienteCCDTO customer) throws DataErrorException;

    List<AbonadoAtributoCCDTO> createSubscriber(ClienteCCDTO customer, AbonadosCCDTO subscriber) throws DataErrorException;

    boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException;

    void unsuscribeServices(AbonadosCCDTO subscriber) throws DataErrorException;
}
