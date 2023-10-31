package es.gossan.mq.it.thirdparties.paymefy.connector;

import es.gossan.common.dto.app.co.cobros.CarteraCODTO;
import es.gossan.common.dto.app.co.cobros.CollectionsCODTO;
import es.gossan.common.dto.app.co.cobros.DevolucionDTO;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface PaymefyConnector {
    public void createInvoice(long invoiceId, DevolucionDTO devolucion, IntroCarteraCODTO introCartera) throws DataErrorException;

    public void updateInvoice(CollectionsCODTO collections, CarteraCODTO cartera) throws DataErrorException;

    public default String getAlias() throws DataErrorException {
        return "undefined";
    }
}
