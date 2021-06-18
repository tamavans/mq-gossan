package es.gossan.mq.itx.personalize.avz.process.controller;

import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.core.exceptions.http.InternalErrorException;
import es.gossan.mq.core.exceptions.http.UnprocessableEntity;
import es.gossan.mq.itx.personalize.avz.process.service.AvanzaService;

@RestController
@Scope("prototype")
@RequestMapping("/api/avanza")
public class ControllerAvanza {

    private static final Logger LOGGER = Logger.getLogger(ControllerAvanza.class);

    @Autowired
    private AvanzaService avanzaService;

    @PostMapping(path = "/control-impagos-golix/{diasAntiguedad}/{diasLimite}")
    public void controlImpagosGolix(@PathVariable int diasAntiguedad, @PathVariable int diasLimite) {
        try {
            avanzaService.controlImpagosGolix(diasAntiguedad, diasLimite);
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }

}