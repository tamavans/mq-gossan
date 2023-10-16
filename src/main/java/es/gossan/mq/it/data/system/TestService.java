package es.gossan.mq.it.data.system;

import es.gossan.common.dto.test.DataDTO;

public interface TestService {

    DataDTO dataPost(DataDTO data);

    DataDTO dataGet();
}
