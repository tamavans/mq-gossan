package es.gossan.mq.itx.personalize.avz.legacy.actions;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.mk.comercial.PaqueteServicioMKDTO;
import es.gossan.common.dto.app.mk.comercial.ServiciosMKDTO;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.it.data.cc.AbonadoServicioCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.PaqueteServiciosMKService;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.MasMovilPostCreateLineAbonadoAction;
import es.gossan.mq.itx.personalize.avz.salesforce.connector.AvzSalesForcePhoneSyncConnector;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@Deprecated
public class MasMovilLegacyAvzPostCreateLineAbonadoActionImpl implements MasMovilPostCreateLineAbonadoAction {

    private static final Logger LOGGER = LogManager.getLogger(MasMovilLegacyAvzPostCreateLineAbonadoActionImpl.class);

    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private PaqueteServiciosMKService paqueteServiciosMKService;
    @Autowired
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;
    @Autowired
    private AvzSalesForcePhoneSyncConnector avzSalesForcePhoneSyncConnector;
    @Autowired
    private AbonadoServicioCCService abonadoServicioCCService;

    @Override
    public void configure(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO entity = abonadosCCService.findById(abonado);

        boolean isNewLine = !UtilsEnum.instance.esTelefono(entity.getTxtTerminal());

        if (entity.getFecInstalacion() == null)
            entity.setFecInstalacion((abonado.getFechaOperacion() == null) ? new Date() : abonado.getFechaOperacion());

        if (isNewLine && !StringUtils.isBlank(abonado.getTxtTerminal())) {
            entity.setTxtTerminal(abonado.getTxtTerminal());
        }

        if (!StringUtils.isBlank(abonado.getTxtAlias())) {
            entity.setTxtAlias(abonado.getTxtAlias());
        }

        entity.setFechaOperacion(new Date());
        entity.setHistorico(Boolean.FALSE);

        Optional<AbonadosCCDTO> fatherSubscriber = getFatherSubscriber(entity);
        if (fatherSubscriber.isPresent()) {
            List<AbonadoServicioCCDTO> services = abonadosCCService.serviciosVigentesObligatoriosYOpcionales(new AbonadosCCDTO(entity.getId()));
            entity.setServicios(services);
            copyServicesInFahterSubscriber(fatherSubscriber.get(), entity, abonado.getFechaOperacion());
        } else {
            addServices(entity, abonado.getFechaOperacion());
        }

        abonadosCCService.modify(entity);

        if (isNewLine) {
            avzSalesForcePhoneSyncConnector.syncPhoneNumber(entity);
        } else {
            AbonadosCCDTO abonadoSalesForce = new AbonadosCCDTO(entity.getId());
            abonadoSalesForce.setFecInstalacion((abonado.getFechaOperacion() == null) ? new Date() : abonado.getFechaOperacion());
            abonadoSalesForce.setTxtTerminal(entity.getTxtTerminal());

            avzSalesForcePhoneSyncConnector.syncPortDate(abonadoSalesForce);
        }

    }

    private Optional<AbonadosCCDTO> getFatherSubscriber(AbonadosCCDTO subscriberChild) {
        if (UtilsEnum.instance.esNumero(subscriberChild.getTxtAlias())) {
            try {
                return Optional.of(abonadosCCService.findById(new AbonadosCCDTO(Long.parseLong(subscriberChild.getTxtAlias()))));
            } catch (NumberFormatException | DataRuleException | DataErrorException e) {
                LOGGER.warn("Padre no encontrado");
                LOGGER.error(e.getMessage(), e);
            }
        }
        return Optional.empty();
    }

    private void copyServicesInFahterSubscriber(AbonadosCCDTO fatherSubscriber, AbonadosCCDTO sonSubscriber, final Date fecFacturacion)
            throws DataRuleException, DataErrorException {

        if (!sonSubscriber.getServicios().isEmpty()) {

            // Busco los servicios opcionales que tienen el padre actualmente para no copiar los servicios que ya exista
            AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
            abonadoServicio.setAbonado(fatherSubscriber);
            List<AbonadoServicioCCDTO> listAbonadoServicioFatherSubscriberActual = lastCodSecAbonandoServicio(
                    abonadoServicioCCService.find(abonadoServicio));

            fatherSubscriber.setServicios(new ArrayList<>());

            PaqueteServicioMKDTO filtroServicios = new PaqueteServicioMKDTO();
            filtroServicios.setPaquete(fatherSubscriber.getPaquete());
            List<PaqueteServicioMKDTO> paqueteServiciosFatherSubscriber = paqueteServiciosMKService.find(filtroServicios);

            if (paqueteServiciosFatherSubscriber != null && !paqueteServiciosFatherSubscriber.isEmpty()) {

                for (PaqueteServicioMKDTO iPaqueteServicioFatherSubscriber : paqueteServiciosFatherSubscriber) {

                    for (AbonadoServicioCCDTO iAbonadoServicioSonSubscriber : sonSubscriber.getServicios()) {

                        if (iPaqueteServicioFatherSubscriber.getServicio().getId().equals(iAbonadoServicioSonSubscriber.getServicio().getId())) {

                            // Busco el servicio que vamos a crear en los servicios actuales del padre
                            AbonadoServicioCCDTO abonadoServicioFatherSubscriberActual = null;
                            for (AbonadoServicioCCDTO iAbonadoServicioFatherSubscriberActual : listAbonadoServicioFatherSubscriberActual) {
                                if (iAbonadoServicioFatherSubscriberActual.getServicio().getId()
                                        .equals(iAbonadoServicioSonSubscriber.getServicio().getId())) {

                                    abonadoServicioFatherSubscriberActual = iAbonadoServicioFatherSubscriberActual;
                                    break;
                                }
                            }

                            // Verificio si podemos crear el servicio
                            // 1- Si no he encontrado el sericio en el padre creo sin problemas
                            // 2- Si lo he encontrado en el padre verifico si puedo por crear por fecha
                            // 2.1- Si la fecha hasta del padre es indefinida no creo ya que el servicio esta activo
                            // 2.2- Si la fecha hasta del padre está definida ajusto la fecha desde del servicio para que no se solapen
                            Date fecDesdeServicioPadre = (fecFacturacion == null) ? iAbonadoServicioSonSubscriber.getFecDesde() : fecFacturacion;
                            boolean crear = true;

                            if (abonadoServicioFatherSubscriberActual != null) {
                                if (abonadoServicioFatherSubscriberActual.getFecHasta() == null) {
                                    crear = false;
                                } else {
                                    if (fecDesdeServicioPadre.compareTo(abonadoServicioFatherSubscriberActual.getFecHasta()) < 0) {
                                        fecDesdeServicioPadre = abonadoServicioFatherSubscriberActual.getFecHasta();
                                    }
                                }
                            }

                            if (crear) {
                                fatherSubscriber.getServicios()
                                        .add(createOptionalService(fatherSubscriber, fecDesdeServicioPadre, iPaqueteServicioFatherSubscriber,
                                                StringUtils.isBlank(iAbonadoServicioSonSubscriber.getTxtConcepto())
                                                        ? iPaqueteServicioFatherSubscriber.getServicio().getName()
                                                        : iAbonadoServicioSonSubscriber.getTxtConcepto() + " " + sonSubscriber.getTxtTerminal()));
                                break;
                            }
                        }
                    }
                }
            }

            if (!fatherSubscriber.getServicios().isEmpty())
                abonadosCCService.modify(fatherSubscriber);
        }

    }

    private AbonadoServicioCCDTO createOptionalService(AbonadosCCDTO abonado, Date fecFacturacion, PaqueteServicioMKDTO item, String txtConcepto) {
        AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
        abonadoServicio.setAbonado(abonado);
        abonadoServicio.setServicio(new ServiciosMKDTO(item.getServicio().getId(), item.getServicio().getName()));
        abonadoServicio.setFecHasta(null);
        abonadoServicio.setFecDesde(UtilsEnum.instance.limpiarFecha(fecFacturacion));
        abonadoServicio.setIndFacturable(item.getIndFacturable());
        abonadoServicio.setNumCiclosFact(item.getNumCiclosFact());
        abonadoServicio.setNumCiclosAplicar(item.getNumCiclosAplicar());
        abonadoServicio.setImpPrecio(item.getImpPrecio());
        abonadoServicio.setTxtConcepto(txtConcepto);
        return abonadoServicio;
    }

    private void addServices(AbonadosCCDTO abonado, Date fecFacturacion) throws DataRuleException, DataErrorException {

        PaqueteServicioMKDTO filtroServicios = new PaqueteServicioMKDTO();
        filtroServicios.setPaquete(abonado.getPaquete());
        List<PaqueteServicioMKDTO> paqueteServicios = paqueteServiciosMKService.find(filtroServicios);

        if (paqueteServicios != null && !paqueteServicios.isEmpty()) {

            Map<Long, List<ServicioMasMovilPRDTO>> relacionServiciosMasMovil = serviciosContratablesMasMovil.serviciosDisponibles();

            if (!relacionServiciosMasMovil.isEmpty()) {

                // Busco los servicios opcionales que tienen el abonado actualmente para no copiar los servicios que ya exista
                AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
                abonadoServicio.setAbonado(abonado);
                List<AbonadoServicioCCDTO> listAbonadoServicioActual = lastCodSecAbonandoServicio(abonadoServicioCCService.find(abonadoServicio));

                if (abonado.getServicios() == null)
                    abonado.setServicios(new ArrayList<>());

                for (PaqueteServicioMKDTO item : paqueteServicios) {
                    if (relacionServiciosMasMovil.containsKey(item.getServicio().getId())) {

                        // Busco el servicio que vamos a crear en los servicios actuales del abonado
                        AbonadoServicioCCDTO abonadoServicioActual = null;
                        for (AbonadoServicioCCDTO iAbonadoServicioActual : listAbonadoServicioActual) {
                            if (iAbonadoServicioActual.getServicio().getId().equals(item.getServicio().getId())) {

                                abonadoServicioActual = iAbonadoServicioActual;
                                break;
                            }
                        }

                        // Verificio si podemos crear el servicio
                        // 1- Si no he encontrado el sericio en el padre creo sin problemas
                        // 2- Si lo he encontrado en el padre verifico si puedo por crear por fecha
                        // 2.1- Si la fecha hasta del padre es indefinida no creo ya que el servicio esta activo
                        // 2.2- Si la fecha hasta del padre está definida ajusto la fecha desde del servicio para que no se solapen
                        Date fecDesdeServicio = (fecFacturacion == null) ? new Date() : fecFacturacion;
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

                        if (crear) {
                            abonado.getServicios().add(createOptionalService(abonado, fecDesdeServicio, item,
                                    item.getServicio().getName() + " " + abonado.getTxtTerminal()));
                        }
                    }
                }
            }
        }
    }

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
