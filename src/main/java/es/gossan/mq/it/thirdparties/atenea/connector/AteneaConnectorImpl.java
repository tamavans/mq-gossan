package es.gossan.mq.it.thirdparties.atenea.connector;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.it.atenea.AteneaDataException;
import es.gossan.it.atenea.service.customer.CustomerService;
import es.gossan.it.atenea.service.line.DismissLineService;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AteneaConnectorImpl implements AteneaConnector {

    private DismissLineService dismissLineService;
    private CustomerService customerService;

    public AteneaConnectorImpl(DismissLineService dismissLineService, CustomerService customerService) {
        this.dismissLineService = dismissLineService;
        this.customerService = customerService;
    }

    @Override
    public void dismissSubscriber(AbonadosCCDTO subscriber) throws DataErrorException {
        try {
            dismissLineService.cancelActiveLine(subscriber.getTxtTerminal());
        } catch (AteneaDataException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    @Override
    public void updateCustomer(ClienteCCDTO customer) throws DataErrorException {
        try {
            customerService.updateCustomer(GetUpdateCustomerRequest.from.customer(customer));
        } catch (AteneaDataException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

}
