package es.gossan.mq.it.thirdparties.service;

import java.util.List;
import java.util.Optional;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.model.FtthInfo;

public interface FtthAPIConnector {

    Optional<String> getCustomerId(AbonadosCCDTO abonado) throws DataErrorException;

    boolean existsCustomer(AbonadosCCDTO abonado) throws DataErrorException;

    String createCustomer(AbonadosCCDTO abonado) throws DataErrorException;

    boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException;

    Optional<FtthInfo> statusService(FtthInfo filter) throws DataErrorException;

    Optional<String> createSuscription(AbonadosCCDTO abonado) throws DataErrorException;

    boolean existsSuscription(AbonadosCCDTO abonado) throws DataErrorException;

    Optional<String> updateSuscription(AbonadosCCDTO abonado) throws DataErrorException;

    void unsubscribeSuscription(AbonadosCCDTO abonado) throws DataErrorException;

    void activateSuscription(AbonadosCCDTO abonado) throws DataErrorException;

    void deactivateSuscription(AbonadosCCDTO abonado) throws DataErrorException;
}
