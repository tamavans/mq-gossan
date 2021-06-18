package es.gossan.mq.it.thirdparties.service;

import es.gossan.mq.it.data.exception.DataErrorException;

public interface SignatureAPIService {

    String getStatus(String reference) throws DataErrorException;

}
