package es.gossan.mq.itx.personalize.avz.salesforce.connector;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;

public interface AvzSalesForcePhoneSyncConnector {

    void syncPhoneNumber(AbonadosCCDTO subscriber);

    void syncPortDate(AbonadosCCDTO subscriber);

    void syncPortRejected(AbonadosCCDTO subscriber, String detail);
}
