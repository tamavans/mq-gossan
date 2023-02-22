package es.gossan.mq.itx.personalize.avz.actions;

import java.util.Date;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.itx.personalize.avz.AvzAbonadoBusiness;
import es.gossan.mq.itx.personalize.avz.AvzSincronizarAbonadoPadre;
import es.gossan.mq.itx.personalize.avz.salesforce.connector.AvzSalesForcePhoneSyncConnector;

@Component("avzPostCreateLineAbonadoActionImpl")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AvzPostCreateLineAbonadoActionImpl implements PostCreateLineAbonadoAction {

    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private AvzSalesForcePhoneSyncConnector avzSalesForcePhoneSyncConnector;
    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private AvzSincronizarAbonadoPadre avzSincronizarAbonadoPadre;
    @Autowired
    private AvzAbonadoBusiness avzAbonadoBusiness;

    @Override
    public void configure(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO entity = abonadosCCService.findById(abonado);

        boolean isNewLine = !UtilsEnum.instance.esTelefono(entity.getTxtTerminal());

        boolean modify = setUpEntity(entity, abonado);

        if (StringUtils.isNoneBlank(entity.getTxtAlias())) {
            if (modify) {
                abonadosCCService.modify(entity);
            }

            avzSincronizarAbonadoPadre.sincronizar(Long.parseLong(entity.getTxtAlias()));
        } else {
            modify = modify || avzAbonadoBusiness.addServices(entity, abonado.getFechaOperacion());

            if (modify) {
                abonadosCCService.modify(abonado);
            }
        }

        Optional<ParamGSDTO> sincronizarSalesforce = gsParamService.find(FinalParamGSEnum.MQ_AVANZA_POST_CREATE_LINE_ABONADO_SINCRONIZAR_SALESFORCE);
        if (sincronizarSalesforce.isPresent() && StringUtils.equals(sincronizarSalesforce.get().getValor(), "1")) {
            if (isNewLine) {
                avzSalesForcePhoneSyncConnector.syncPhoneNumber(entity);
            } else {
                AbonadosCCDTO abonadoSalesForce = new AbonadosCCDTO(entity.getId());
                abonadoSalesForce.setFecInstalacion((abonado.getFechaOperacion() == null) ? new Date() : abonado.getFechaOperacion());
                abonadoSalesForce.setTxtTerminal(entity.getTxtTerminal());

                avzSalesForcePhoneSyncConnector.syncPortDate(abonadoSalesForce);
            }
        }
    }

    @Override
    public void rejected(AbonadosCCDTO abonado, String detail) throws DataRuleException, DataErrorException {
        // Optional<ParamGSDTO> sincronizarSalesforce =
        // gsParamService.find(FinalParamGSEnum.MQ_AVANZA_POST_CREATE_LINE_ABONADO_SINCRONIZAR_SALESFORCE);
        // if (sincronizarSalesforce.isPresent() && StringUtils.equals(sincronizarSalesforce.get().getValor(), "1")) {
        // Descomentar cuando quieran que les notifiquemos las portabilidades rechazadas.
        // avzSalesForcePhoneSyncConnector.syncPortRejected(abonado, detail);
        // }
    }

    private boolean setUpEntity(AbonadosCCDTO entity, AbonadosCCDTO abonado) {
        boolean modify = false;

        if (entity.getFecInstalacion() == null && entity.getFecBaja() == null) {
            modify = true;
            entity.setFecInstalacion((abonado.getFechaOperacion() == null) ? new Date() : abonado.getFechaOperacion());
        }

        if (!UtilsEnum.instance.esTelefono(entity.getTxtTerminal()) && !StringUtils.isBlank(abonado.getTxtTerminal())) {
            modify = true;
            entity.setTxtTerminal(abonado.getTxtTerminal());
        }

        if (!StringUtils.isBlank(abonado.getTxtAlias()) && !StringUtils.equalsAnyIgnoreCase(entity.getTxtAlias(), abonado.getTxtAlias())) {
            modify = true;
            entity.setTxtAlias(abonado.getTxtAlias());
        }

        if (modify) {
            entity.setFechaOperacion(new Date());
            entity.setHistorico(Boolean.FALSE);
        }

        return modify;
    }
}
