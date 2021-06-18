package es.gossan.mq.it.data.system;

import java.util.Optional;

import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface GSParamService {

    Optional<ParamGSDTO> find(FinalParamGSEnum param) throws DataErrorException;

    Optional<ParamGSDTO> find(String key) throws DataErrorException;
}
