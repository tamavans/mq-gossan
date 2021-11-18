package es.gossan.mq.it.thirdparties.actions;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.bi.facturacion.CargosBIDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.mk.comercial.ServiciosMKDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.it.data.bi.CargosBIService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.ServiciosMKService;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AbonadoServiceLocatorCargoExtraImpl implements AbonadoServiceLocator {

    @Autowired
    private AbonadosCCService abonadosCCService;

    @Autowired
    private CargosBIService cargosBIService;

    @Autowired
    private ServiciosMKService serviciosMKService;

    @Override
    public List<AbonadoServicioCCDTO> acquireServices(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            List<AbonadoServicioCCDTO> listAbonadoServicios = abonadosCCService.serviciosVigentesObligatoriosYOpcionales(abonado);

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

    protected List<AbonadoServicioCCDTO> serviciosFromCargos(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        List<AbonadoServicioCCDTO> listAbonadoServicios = new ArrayList<>();

        CargosBIDTO cargoFilter = new CargosBIDTO();
        cargoFilter.setCodAbonado(abonado.getId());

        List<CargosBIDTO> listCargos = cargosBIService.find(cargoFilter);

        if (listCargos != null) {
            for (CargosBIDTO cargoLoop : listCargos) {
                if (cargoActivo(cargoLoop)) {
                    AbonadoServicioCCDTO abonadoServicio = cargoToServicio(cargoLoop, abonado);
                    if (abonadoServicio != null)
                        listAbonadoServicios.add(abonadoServicio);
                }
            }
        }

        return listAbonadoServicios;
    }

    private boolean cargoActivo(CargosBIDTO cargo) {
        Date now = UtilsEnum.instance.limpiarFecha(Calendar.getInstance().getTime());
        Date fecDesde = UtilsEnum.instance.limpiarFecha(cargo.getFecCargos());
        Date fecHasta = cargo.getPeriodo().getFecHasta() == null ? null : UtilsEnum.instance.limpiarFecha(cargo.getPeriodo().getFecHasta());
        return fecDesde.compareTo(now) <= 0 && (fecHasta == null || fecHasta.compareTo(now) > 0);
    }

    private AbonadoServicioCCDTO cargoToServicio(CargosBIDTO cargo, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {

        List<ServiciosMKDTO> listServicios = serviciosMKService.findAll();

        for (ServiciosMKDTO servicioLoop : listServicios) {
            if (servicioLoop.getConceptoCargo().getId().equals(cargo.getConcepto().getId())) {

                AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
                abonadoServicio.setAbonado(abonado);
                abonadoServicio.setServicio(servicioLoop);
                abonadoServicio.setFecDesde(cargo.getFecCargos());

                // El servicio por defecto le establecemos un mes de vigencia
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(cargo.getFecCargos());
                calendar.add(Calendar.MONTH, 1);

                abonadoServicio.setFecHasta(calendar.getTime());

                return abonadoServicio;
            }
        }

        return null;
    }
}
