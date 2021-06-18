package es.gossan.mq.itx.personalize.avz.salesforce.connector;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;

public interface AvzSalesForceSyncConnector {

    void syncClienteConDeuda(ClienteCCDTO cliente, double deuda);
}
