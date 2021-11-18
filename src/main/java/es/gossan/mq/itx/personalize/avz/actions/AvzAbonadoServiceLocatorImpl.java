package es.gossan.mq.itx.personalize.avz.actions;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.mk.comercial.PaqueteServicioMKDTO;
import es.gossan.common.dto.app.mk.comercial.PaquetesMKDTO;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.PaqueteServiciosMKService;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocatorCargoExtraImpl;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AvzAbonadoServiceLocatorImpl extends AbonadoServiceLocatorCargoExtraImpl implements AbonadoServiceLocator {

    private static final int PAQUETE_LINEAS_ADICIONALES = 99;

    @Autowired
    private PaqueteServiciosMKService paqueteServiciosMKService;

    @Autowired
    private AbonadosCCService abonadosCCService;

    @Override
    public List<AbonadoServicioCCDTO> acquireServices(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            List<AbonadoServicioCCDTO> listAbonadoServicios;

            if (abonado.getPaquete() == null || abonado.getPaquete().getId() == null)
                throw new DataErrorException("El abonado no tiene paquete");

            if (abonado.getPaquete().getId() == PAQUETE_LINEAS_ADICIONALES) {
                listAbonadoServicios = abonadosCCService.serviciosVigentesObligatoriosYOpcionales(abonado);
            } else {
                PaqueteServicioMKDTO filtro = new PaqueteServicioMKDTO();
                filtro.setPaquete(new PaquetesMKDTO(abonado.getPaquete().getId()));
                filtro.setVigente(true);

                List<PaqueteServicioMKDTO> list = paqueteServiciosMKService.find(filtro);

                listAbonadoServicios = list.stream().map(pservicio -> {
                    AbonadoServicioCCDTO aservicio = new AbonadoServicioCCDTO();
                    aservicio.setAbonado(abonado);
                    aservicio.setServicio(pservicio.getServicio());
                    aservicio.setFecDesde(abonado.getFecInstalacion() == null ? abonado.getFecAlta() : abonado.getFecInstalacion());
                    return aservicio;
                }).collect(Collectors.toList());
            }

            if (listAbonadoServicios == null) {
                listAbonadoServicios = new ArrayList<>();
            }

            List<AbonadoServicioCCDTO> listAbonadoServiciosFromCargos = serviciosFromCargos(abonado);

            List<AbonadoServicioCCDTO> list = new ArrayList<>();

            list.addAll(listAbonadoServicios);
            list.addAll(listAbonadoServiciosFromCargos);

            return list;
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
    }
}
