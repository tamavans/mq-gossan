package es.gossan.mq.it.thirdparties.golix.process.controller;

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
import es.gossan.mq.it.thirdparties.golix.process.service.GolixService;

@RestController
@Scope("prototype")
@RequestMapping("/api/thirdparties/golix")
public class ControllerGolix {

    private static final Logger LOGGER = Logger.getLogger(ControllerGolix.class);

    @Autowired
    private GolixService golixService;

    @PostMapping(path = "/activateSuscription/{codAbonado}")
    public void activateSuscription(@PathVariable long codAbonado) {
        try {
            golixService.activateSuscription(codAbonado);
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }

    @PostMapping(path = "/deactivateSuscription/{codAbonado}")
    public void deactivateSuscription(@PathVariable long codAbonado) {
        try {
            golixService.deactivateSuscription(codAbonado);
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }
}