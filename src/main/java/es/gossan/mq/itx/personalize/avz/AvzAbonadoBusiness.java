package es.gossan.mq.itx.personalize.avz;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.mk.comercial.PaqueteServicioMKDTO;
import es.gossan.common.dto.app.mk.comercial.ServiciosMKDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.dto.app.pr.ServicioPTVMovilPRDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.mq.it.data.cc.AbonadoServicioCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.PaqueteServiciosMKService;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.ptv.movil.actions.ServiciosContratablesPTV;

@Component("avzAbonadoBusiness")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AvzAbonadoBusiness {

    private static final Log LOGGER = LogFactory.getLog(AvzAbonadoBusiness.class);

    @Autowired
    private AbonadoServicioCCService abonadoServicioCCService;
    @Autowired
    private PaqueteServiciosMKService paqueteServiciosMKService;
    @Autowired
    private ServiciosContratablesPTV serviciosContratablesPTV;
    @Autowired
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;

    public boolean addServices(AbonadosCCDTO abonado, Date fecFacturacion) throws DataRuleException, DataErrorException {

        if (abonado.getPaquete().getId() == 99)
            throw new DataRuleException(
                    " El abonado " + abonado.getTxtTerminal() + " no puede tener asociado el paquete " + abonado.getPaquete().getName());

        PaqueteServicioMKDTO filtroServicios = new PaqueteServicioMKDTO();
        filtroServicios.setPaquete(abonado.getPaquete());
        List<PaqueteServicioMKDTO> paqueteServicios = paqueteServiciosMKService.find(filtroServicios);
        boolean modify = false;

        if (paqueteServicios != null && !paqueteServicios.isEmpty()) {

            // Busco los servicios opcionales que tienen el abonado actualmente para no copiar los servicios que ya exista
            AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
            abonadoServicio.setAbonado(abonado);
            List<AbonadoServicioCCDTO> listAbonadoServicioActual = lastCodSecAbonandoServicio(abonadoServicioCCService.find(abonadoServicio));

            if (abonado.getServicios() == null)
                abonado.setServicios(new ArrayList<>());

            for (PaqueteServicioMKDTO item : paqueteServicios) {
                if (item.getbIndOpcional().equals(Boolean.TRUE) && hasServicioContratable(item.getServicio().getId(), abonado.getCodProvision())) {

                    // Busco el servicio que vamos a crear en los servicios actuales del abonado
                    AbonadoServicioCCDTO abonadoServicioActual = null;
                    for (AbonadoServicioCCDTO iAbonadoServicioActual : listAbonadoServicioActual) {
                        if (iAbonadoServicioActual.getServicio().getId().equals(item.getServicio().getId()) && (abonadoServicioActual == null
                                || iAbonadoServicioActual.getFecDesde().compareTo(abonadoServicioActual.getFecDesde()) > 0)) {

                            abonadoServicioActual = iAbonadoServicioActual;
                        }
                    }

                    // Verificio si podemos crear el servicio
                    // 1- Si no he encontrado el sericio en el padre creo sin problemas
                    // 2- Si lo he encontrado en el padre verifico si puedo por crear por fecha
                    // 2.1- Si la fecha hasta del padre es indefinida no creo ya que el servicio esta activo
                    // 2.2- Si la fecha hasta del padre está definida ajusto la fecha desde del servicio para que no se solapen
                    Date fecDesdeServicio = (fecFacturacion == null) ? abonado.getFecDesde() : fecFacturacion;
                    boolean crear = true;

                    if (abonadoServicioActual != null) {
                        if (abonadoServicioActual.getFecHasta() == null) {
                            crear = false;
                        } else {
                            if (fecDesdeServicio.compareTo(abonadoServicioActual.getFecHasta()) < 0) {
                                fecDesdeServicio = abonadoServicioActual.getFecHasta();
                            }
                        }
                    }

                    // El servicio se tiene que crear dentro de la fecha de vigencia del abonado
                    if (crear && abonado.getFecBaja() != null && fecDesdeServicio.compareTo(abonado.getFecBaja()) >= 0) {
                        crear = false;
                    }

                    if (crear && paqueteServicioValido(item, fecDesdeServicio)) {
                        modify = true;
                        abonado.getServicios().add(createOptionalService(abonado, fecDesdeServicio, item,
                                item.getServicio().getName() + " " + abonado.getTxtTerminal()));
                    }
                }
            }
        }

        return modify;
    }

    private boolean paqueteServicioValido(PaqueteServicioMKDTO item, Date fecha) {
        if (fecha.compareTo(item.getFecDesde()) < 0)
            return true;

        if (item.getFecHasta() == null) {
            return fecha.compareTo(item.getFecDesde()) >= 0;
        } else {
            return fecha.compareTo(item.getFecDesde()) >= 0 && fecha.compareTo(item.getFecHasta()) < 0;
        }
    }

    private boolean hasServicioContratablePTV(long codServicio) throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioPTVMovilPRDTO>> serviciosContratables = serviciosContratablesPTV.serviciosDisponibles();

        return serviciosContratables != null && !serviciosContratables.isEmpty() && serviciosContratables.containsKey(codServicio);
    }

    private boolean hasServicioContratableMasmovil(long codServicio) throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioMasMovilPRDTO>> serviciosContratables = serviciosContratablesMasMovil.serviciosDisponibles();

        return serviciosContratables != null && !serviciosContratables.isEmpty() && serviciosContratables.containsKey(codServicio);
    }

    private boolean hasServicioContratable(long codServicio, Integer codProvision) throws DataRuleException, DataErrorException {
        if (codProvision != null) {
            if (codProvision == ProvisionEnum.MASMOVIL.getValue()) {
                return hasServicioContratableMasmovil(codServicio);
            } else if (codProvision == ProvisionEnum.PTV_MOVIL.getValue()) {
                return hasServicioContratablePTV(codServicio);
            }
        }

        return false;
    }

    private AbonadoServicioCCDTO createOptionalService(AbonadosCCDTO abonado, Date fecDesde, PaqueteServicioMKDTO item, String txtConcepto) {
        AbonadoServicioCCDTO abonadoServicio;
        abonadoServicio = new AbonadoServicioCCDTO();
        abonadoServicio.setAbonado(abonado);
        abonadoServicio.setServicio(new ServiciosMKDTO(item.getServicio().getId(), item.getServicio().getName()));
        abonadoServicio.setFecHasta(null);
        abonadoServicio.setFecDesde(UtilsEnum.instance.limpiarFecha(fecDesde));
        abonadoServicio.setIndFacturable(item.getIndFacturable());
        abonadoServicio.setNumCiclosFact(item.getNumCiclosFact());
        abonadoServicio.setNumCiclosAplicar(item.getNumCiclosAplicar());
        abonadoServicio.setImpPrecio(item.getImpPrecio());
        abonadoServicio.setTxtConcepto(txtConcepto);

        logger(abonadoServicio, true);

        return abonadoServicio;
    }

    private void logger(AbonadoServicioCCDTO abonadoServicio, boolean create) {
        StringBuilder sb = new StringBuilder();

        if (create)
            sb.append("Servicio opcional creado");
        else
            sb.append("Servicio opcional modificado");

        sb.append(" >> Abonado ").append(abonadoServicio.getAbonado().getId());
        sb.append(" >> Servicio ").append(abonadoServicio.getServicio().getId());
        sb.append(" >> Fecha desde ").append(new SimpleDateFormat(GosFormatter.Date.EXTEND_DATE_FORMAT).format(abonadoServicio.getFecDesde()));
        sb.append(" >> Fecha hasta ").append(abonadoServicio.getFecHasta() == null ? ""
                : new SimpleDateFormat(GosFormatter.Date.EXTEND_DATE_FORMAT).format(abonadoServicio.getFecHasta()));
        sb.append(" >> Importe ").append(abonadoServicio.getImpPrecio());
        sb.append(" >> Concepto ").append(abonadoServicio.getTxtConcepto());

        LOGGER.info(sb.toString());
    }

    // Esta función recibe una lista de abonadoServicios y devuelve la misma lista sólo cón los codSec más altos por cada servicio.
    //
    // El motivo de utizar esta función es que el find de abonado-servicio al hacer el fitro por cod_sec filtra por "AND abs.FEC_DESDE =
    // sub.FEC_DESDE" y devuelve más resultados de los esperados
    //
    private List<AbonadoServicioCCDTO> lastCodSecAbonandoServicio(List<AbonadoServicioCCDTO> abonadoServicio) {
        List<AbonadoServicioCCDTO> list = new ArrayList<>();

        for (AbonadoServicioCCDTO iAbonadoServicioIn : abonadoServicio) {

            for (AbonadoServicioCCDTO iAbonadoServicioOut : list) {

                if (iAbonadoServicioIn.getServicio().getId().equals(iAbonadoServicioOut.getServicio().getId())) {

                    if (iAbonadoServicioIn.getId() > iAbonadoServicioOut.getId()) {
                        list.remove(iAbonadoServicioOut);
                    }
                    break;
                }
            }

            list.add(iAbonadoServicioIn);
        }

        return list;
    }
}
