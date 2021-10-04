package es.gossan.mq.it.comunication;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface MailService {

    void send(MailDTO dto) throws DataErrorException;

    void send(MailDTO dto, ClienteCCDTO cliente) throws DataErrorException;

}
