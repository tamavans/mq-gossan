package es.gossan.mq.it.thirdparties.paymefy.connector;

import es.gossan.common.dto.app.co.cobros.CarteraCODTO;
import es.gossan.common.dto.app.co.cobros.DevolucionDTO;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface PaymefyConnector {
    public void createInvoice(long invoiceId, String collectorAlias, DevolucionDTO devolucion, IntroCarteraCODTO introCartera)
            throws DataErrorException;

    /**
     * 
     * @param collectorAlias
     *            Alias del colector de Paymefy sobre el que se realizará el pago.
     * @param carteraOriginal
     *            Cartera original sobre la que se va a realizar el pago.
     * @param introCarteraCreado
     *            Nuevo registro creado en introCartera durante el pago.
     * @throws DataErrorException
     */
    public void updateInvoice(String collectorAlias, CarteraCODTO carteraOriginal, IntroCarteraCODTO introCarteraCreado) throws DataErrorException;
}
