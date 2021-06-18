package es.gossan.mq.it.thirdparties.lleidanet.connector;

import java.util.Optional;

import es.gossan.it.lleidanet.LleidaNetDataException;
import es.gossan.it.lleidanet.LleidaNetService;
import es.gossan.it.lleidanet.model.RequestGetSignatureStatusDTO;
import es.gossan.it.lleidanet.model.ResponseGetSignatureStatusDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.service.SignatureAPIService;

public class SignatureLleidaNetConnector implements SignatureAPIService {

    private LleidaNetService service = null;

    public SignatureLleidaNetConnector(LleidaNetService service) {
        this.service = service;
    }

    @Override
    public String getStatus(String reference) throws DataErrorException {
        Optional<ResponseGetSignatureStatusDTO> response;

        try {
            RequestGetSignatureStatusDTO requestGetSignatureStatus = new RequestGetSignatureStatusDTO();

            requestGetSignatureStatus.setSignatureId(reference);

            response = service.getSignatureStatus(requestGetSignatureStatus);

        } catch (LleidaNetDataException e) {
            throw new DataErrorException(e.getMessage(), e);
        }

        if (!response.isPresent())
            throw new DataErrorException("No data");

        return response.get().getSignatureStatus();
    }

}
