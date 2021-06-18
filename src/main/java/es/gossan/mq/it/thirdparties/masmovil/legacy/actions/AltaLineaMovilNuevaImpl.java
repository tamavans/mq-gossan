package es.gossan.mq.it.thirdparties.masmovil.legacy.actions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.it.telefonia.movil.BonoDTO;
import es.gossan.common.dto.app.it.telefonia.movil.ClienteTelfoniaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.LineaTelefonicaDTO;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.ExtractMessageException;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.masmovil.legacy.connector.MasMovilLegacyConnector;

@Component("legacyAltaLineaMovilNueva")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AltaLineaMovilNuevaImpl implements AltaLineaMovilNueva {

    @Autowired
    private MasMovilLegacyConnector masMovilConnector;
    @Autowired
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    private void validarAltaLineaNueva(Map<Long, String> mapAtributos) throws DataRuleException {
        if (!mapAtributos.containsKey(Constantes.Atributos.Telefonia.MOVIL_ICCID)) {
            throw new DataRuleException("Falta ICCID");
        }
    }

    @Override
    public LineaTelefonicaDTO crear(ClienteTelfoniaDTO cliente, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {

        LineaTelefonicaDTO linea = new LineaTelefonicaDTO(abonado.getCliente().getTxtIndfiscal(), abonado.getTxtTerminal());
        validarAltaLineaNueva(abonado.getAttributeMap());

        linea.setReferenciaCliente(cliente.getReferencia());
        linea.setIcc(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
        linea.setReferenciaCliente(cliente.getReferencia());

        linea.setBonos(new ArrayList<>());

        Map<Long, List<ServicioMasMovilPRDTO>> serviciosDisponiblesMasMovil = serviciosContratablesMasMovil.serviciosDisponibles();
        List<ServicioMasMovilPRDTO> serviciosAContratarEnMasMovil = null;
        for (AbonadoServicioCCDTO servicioContratado : abonado.getServicios()) {
            if (serviciosDisponiblesMasMovil.containsKey(servicioContratado.getServicio().getId())) {
                serviciosAContratarEnMasMovil = serviciosDisponiblesMasMovil.get(servicioContratado.getServicio().getId());
                for (ServicioMasMovilPRDTO srvMasMovil : serviciosAContratarEnMasMovil) {
                    if (srvMasMovil.getIndTarifa() != null && srvMasMovil.getIndTarifa().intValue() == 1) {
                        linea.setSiglaTarifa(srvMasMovil.getRefMasMovil());
                    } else {
                        linea.getBonos().add(new BonoDTO(srvMasMovil.getRefMasMovil(), srvMasMovil.getRefMasMovil()));
                    }
                }
            }
        }

        try {
            masMovilConnector.createNewLine(linea);
            crearAtributoEstadoTelefonia(abonado, ConstantesMQ.Messages.EN_CURSO);
        } catch (DataRuleException e) {
            crearAtributoEstadoTelefonia(abonado, "Error " + ExtractMessageException.messages(e));
            throw e;
        } catch (Exception e) {
            crearAtributoEstadoTelefonia(abonado, "Error " + e.getMessage());
            throw e;
        }
        return linea;
    }

    private void crearAtributoEstadoTelefonia(AbonadosCCDTO abonado, String estado) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO atributoEnCurso = new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        atributoEnCurso.setName(StringUtils.substring(estado, 0, 100));

        abonadosAtributosCCService.persistir(atributoEnCurso);
    }

}
