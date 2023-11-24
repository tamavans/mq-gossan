package es.gossan.mq.itx.personalize.avz;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.bi.facturacion.ClientesBIDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.mk.comercial.PaqueteServicioMKDTO;
import es.gossan.common.dto.app.mk.comercial.PaquetesMKDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.it.data.bi.ClientesBIService;
import es.gossan.mq.it.data.cc.AbonadoServicioCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.PaqueteServiciosMKService;

@Component("avzSincronizarAbonadoPadre")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AvzSincronizarAbonadoPadre {

    private static class ExtraData {
        private static final String SEPARATOR_CHARS = "#";
        private long codAbonado;
        private long codSec;

        ExtraData(long codAbonado, long codSec) {
            this.codAbonado = codAbonado;
            this.codSec = codSec;
        }

        public long getCodAbonado() {
            return codAbonado;
        }

        @SuppressWarnings("unused")
        public void setCodAbonado(long codAbonado) {
            this.codAbonado = codAbonado;
        }

        public long getCodSec() {
            return codSec;
        }

        @SuppressWarnings("unused")
        public void setCodSec(long codSec) {
            this.codSec = codSec;
        }

        public static ExtraData build(String extraData) {
            String[] split = StringUtils.split(extraData, SEPARATOR_CHARS);
            return new ExtraData(Long.parseLong(split[0]), Long.parseLong(split[1]));
        }

        public String toString() {
            return codAbonado + SEPARATOR_CHARS + codSec;
        }
    }

    private static class MapServiciosOpcionales {
        private static final String SEPARATOR_CHARS = "#";
        private Map<String, AbonadoServicioCCDTO> map;

        public MapServiciosOpcionales() {
            map = new TreeMap<>();
        }

        public void put(long codAbonado, long codServicio, long codSec, AbonadoServicioCCDTO value) {
            map.put(key(codAbonado, codServicio, codSec), value);
        }

        public AbonadoServicioCCDTO get(long codAbonado, long codServicio, long codSec) {
            return map.get(key(codAbonado, codServicio, codSec));
        }

        public void remove(long codAbonado, long codServicio, long codSec) {
            map.remove(key(codAbonado, codServicio, codSec));
        }

        private String key(long codAbonado, long codServicio, long codSec) {
            return codAbonado + SEPARATOR_CHARS + codServicio + SEPARATOR_CHARS + codSec;
        }

        public Set<Entry<String, AbonadoServicioCCDTO>> entrySet() {
            return map.entrySet();
        }

        public static MapServiciosOpcionales build(List<AbonadosCCDTO> listAbonadosHijos) {
            MapServiciosOpcionales mapServiciosOpcionales = new MapServiciosOpcionales();

            for (AbonadosCCDTO abonadoLoop : listAbonadosHijos) {
                if (abonadoLoop.getServicios() != null) {
                    for (AbonadoServicioCCDTO abonadoServicioLoop : abonadoLoop.getServicios()) {
                        mapServiciosOpcionales.put(abonadoServicioLoop.getAbonado().getId(), abonadoServicioLoop.getServicio().getId(),
                                abonadoServicioLoop.getId(), abonadoServicioLoop);
                    }
                }
            }

            return mapServiciosOpcionales;
        }
    }

    @Autowired
    private AbonadoServicioCCService abonadoServicioCCService;
    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private PaqueteServiciosMKService paqueteServiciosMKService;
    @Autowired
    private ClientesBIService clientesBIService;

    public void sincronizar(long codAbonadoPadre) throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonadoPadre = findAbonadoPadre(codAbonadoPadre);

        Map<Long, PaqueteServicioMKDTO> mapServiciosOpcionalesPaquete99 = mapServiciosOpcionalesPaquete(new PaquetesMKDTO(99l));

        List<AbonadosCCDTO> listAbonadosHijos = findAbonadosHijos(abonadoPadre, false, mapServiciosOpcionalesPaquete99);

        if (listAbonadosHijos != null && !listAbonadosHijos.isEmpty()) {
            validarCliente(abonadoPadre, listAbonadosHijos);

            MapServiciosOpcionales mapServiciosOpcionalesHijos = MapServiciosOpcionales.build(listAbonadosHijos);
            Map<Long, PaqueteServicioMKDTO> mapServiciosOpcionalesPaquetesAbonadoPadre = mapServiciosOpcionalesAbonadoPadre(abonadoPadre);

            validarServicios(abonadoPadre.getTxtTerminal(), abonadoPadre.getPaquete().getName(), mapServiciosOpcionalesHijos,
                    mapServiciosOpcionalesPaquetesAbonadoPadre);

            /*
             * La fecha de operación la vamos a utilizar para ordenar los servicios detal manera que, no podruzcan error de solape al modificar
             * servicios que tienen más de un codsec
             */
            inicializarFecOperacionServicios(abonadoPadre);

            boolean modificar = false;
            boolean habiaExtraDataNull = false;
            boolean habiaExtraDataNotNull = false;
            boolean sincronizarAbonadoServicio;

            /*
             * Sincronizo los servicios opcionales que tiene el abonado padre, eliminando aquellos que no existan en los hijos
             */
            for (AbonadoServicioCCDTO abonadoServicioPadreLoop : abonadoPadre.getServicios()) {
                if (mapServiciosOpcionalesPaquete99.containsKey(abonadoServicioPadreLoop.getServicio().getId())) {
                    if (abonadoServicioPadreLoop.getExtraData() == null) {
                        habiaExtraDataNull = true;

                        abonadoPadre.getServiciosBorrados().add(abonadoServicioPadreLoop);
                    } else {
                        habiaExtraDataNotNull = true;

                        ExtraData extraData = ExtraData.build(abonadoServicioPadreLoop.getExtraData());
                        AbonadoServicioCCDTO abonadoServicioHijo = mapServiciosOpcionalesHijos.get(extraData.getCodAbonado(),
                                abonadoServicioPadreLoop.getServicio().getId(), extraData.getCodSec());

                        if (abonadoServicioHijo == null) {
                            abonadoPadre.getServiciosBorrados().add(abonadoServicioPadreLoop);
                        } else {
                            if (mapServiciosOpcionalesPaquetesAbonadoPadre.containsKey(abonadoServicioHijo.getServicio().getId())) {

                                abonadoServicioHijo.setImpPrecio(
                                        mapServiciosOpcionalesPaquetesAbonadoPadre.get(abonadoServicioHijo.getServicio().getId()).getImpPrecio());

                                sincronizarAbonadoServicio = sincronizarAbonadoServicio(abonadoServicioPadreLoop, abonadoServicioHijo);
                                modificar = modificar || sincronizarAbonadoServicio;

                                // Elimino del mapa de servicios opcionales del hijo el servicio tratado
                                mapServiciosOpcionalesHijos.remove(extraData.getCodAbonado(), abonadoServicioPadreLoop.getServicio().getId(),
                                        extraData.getCodSec());
                            } else {
                                abonadoPadre.getServiciosBorrados().add(abonadoServicioPadreLoop);
                            }
                        }
                    }
                }
            }

            /**
             * Elimino de los servicios del abonado padre, aquellos que vamos a eliminar
             */
            for (AbonadoServicioCCDTO abonadoServicioBorradoPadreLoop : abonadoPadre.getServiciosBorrados()) {
                modificar = true;
                abonadoPadre.getServicios().remove(abonadoServicioBorradoPadreLoop);
            }

            /**
             * Trato los servicios opcionales del hijos que no estaban ya configurados en el padre
             */
            for (Entry<String, AbonadoServicioCCDTO> entryLoop : mapServiciosOpcionalesHijos.entrySet()) {
                AbonadoServicioCCDTO abonadoServicioHijo = entryLoop.getValue();

                if (mapServiciosOpcionalesPaquetesAbonadoPadre.containsKey(abonadoServicioHijo.getServicio().getId())) {

                    ExtraData extraData = new ExtraData(abonadoServicioHijo.getAbonado().getId(), abonadoServicioHijo.getId());

                    AbonadoServicioCCDTO abonadoServicioPadre = new AbonadoServicioCCDTO();
                    abonadoServicioPadre.setExtraData(extraData.toString());
                    abonadoServicioPadre.setServicio(abonadoServicioHijo.getServicio());

                    abonadoServicioHijo
                            .setImpPrecio(mapServiciosOpcionalesPaquetesAbonadoPadre.get(abonadoServicioHijo.getServicio().getId()).getImpPrecio());

                    sincronizarAbonadoServicio = sincronizarAbonadoServicio(abonadoServicioPadre, abonadoServicioHijo);
                    modificar = modificar || sincronizarAbonadoServicio;

                    /*
                     * Primera ejecución sobre el abonado, hay que ajustar el prorrateo
                     */
                    if (habiaExtraDataNull && !habiaExtraDataNotNull
                            && abonadoServicioPadre.getFecDesde().compareTo(fecDesdePeriodoNoFacturado(abonadoPadre.getCliente().getId())) < 0) {

                        abonadoServicioPadre.setIndProrrateo(0);
                    }

                    abonadoPadre.getServicios().add(abonadoServicioPadre);
                }
            }

            ordenarAbonadoServicios(abonadoPadre);

            limpiarFecOperacionServicios(abonadoPadre);

            validarSolapeAbonadoServicio(abonadoPadre);

            validarServiciosEnVigorSiEstanEnPaqueteEnVigor(abonadoPadre);

            if (modificar) {
                abonadoPadre.setPropagateMQ(false);
                abonadosCCService.modify(abonadoPadre);
            }
        }
    }

    private void ordenarAbonadoServicios(AbonadosCCDTO abonadoPadre) {
        Collections.sort(abonadoPadre.getServicios(), new Comparator<AbonadoServicioCCDTO>() {

            @Override
            public int compare(AbonadoServicioCCDTO o1, AbonadoServicioCCDTO o2) {
                if (o1 == o2) {
                    return 0;
                } else {
                    if (o1.getServicio().getId().equals(o2.getServicio().getId())) {
                        return o1.getFecOperacion().compareTo(o2.getFecOperacion());
                    } else {
                        return o1.getServicio().getId().compareTo(o2.getServicio().getId());
                    }
                }
            }
        });
    }

    private void validarServiciosEnVigorSiEstanEnPaqueteEnVigor(AbonadosCCDTO abonadoPadre) throws DataRuleException, DataErrorException {
        StringBuilder error = new StringBuilder();
        Map<Long, PaqueteServicioMKDTO> mapServiciosOpcionalesPaquete99 = mapServiciosOpcionalesPaquete(abonadoPadre.getPaquete());

        for (AbonadoServicioCCDTO abonadoServicioPadreLoop : abonadoPadre.getServicios()) {
            if (abonadoServicioPadreLoop.getFecHasta() == null
                    && !mapServiciosOpcionalesPaquete99.containsKey(abonadoServicioPadreLoop.getServicio().getId())) {
                if (!error.toString().isEmpty()) {
                    error.append(" ---- ");
                }

                if (StringUtils.isNotBlank(abonadoServicioPadreLoop.getTxtConcepto())) {
                    error.append("Servicio " + abonadoServicioPadreLoop.getTxtConcepto());
                } else {
                    error.append("Servicio " + abonadoServicioPadreLoop.getServicio().getName());
                }
            }
        }

        if (!error.toString().isEmpty()) {
            throw new DataErrorException(
                    "El abonado padre " + abonadoPadre.getTxtTerminal() + " que pertenece al cliente " + abonadoPadre.getCliente().getId()
                            + " tiene servicios en vigor que no pertenence al paquete en vigor, por tanto, no se cobrarán: ---- " + error.toString());
        }
    }

    private boolean sincronizarAbonadoServicio(AbonadoServicioCCDTO abonadoServicioPadre, AbonadoServicioCCDTO abonadoServicioHijo) {
        boolean sincronizado = false;

        /*
         * Establecemos en fecOperacion un valor que nos indicará como hay que ordenadar los servicios para que al guardar los cambios no se produzca
         * solape de fechas.
         */
        Calendar calendar = Calendar.getInstance();
        calendar.set(4000, 0, 1, 0, 0, 0);

        if (abonadoServicioPadre.getId() != null) {
            calendar.setTimeInMillis(
                    calendar.getTimeInMillis() + milisegundosEntreDosFechas(abonadoServicioHijo.getFecDesde(), abonadoServicioHijo.getFecHasta())
                            - milisegundosEntreDosFechas(abonadoServicioPadre.getFecDesde(), abonadoServicioPadre.getFecHasta()));
        }

        abonadoServicioPadre.setFecOperacion(calendar.getTime());

        if (UtilsEnum.instance.compararFechas(abonadoServicioPadre.getFecDesde(), abonadoServicioHijo.getFecDesde()) != 0) {
            sincronizado = true;
            abonadoServicioPadre.setFecDesde(abonadoServicioHijo.getFecDesde());
        }

        if (UtilsEnum.instance.compararFechas(abonadoServicioPadre.getFecHasta(), abonadoServicioHijo.getFecHasta()) != 0) {
            sincronizado = true;
            abonadoServicioPadre.setFecHasta(abonadoServicioHijo.getFecHasta());
        }

        if (!Objects.equals(abonadoServicioPadre.getImpPrecio(), abonadoServicioHijo.getImpPrecio())) {
            sincronizado = true;
            abonadoServicioPadre.setImpPrecio(abonadoServicioHijo.getImpPrecio());
        }

        if (!StringUtils.equals(abonadoServicioPadre.getTxtConcepto(),
                abonadoServicioHijo.getServicio().getName() + " " + abonadoServicioHijo.getAbonado().getTxtTerminal())) {
            sincronizado = true;
            abonadoServicioPadre
                    .setTxtConcepto(abonadoServicioHijo.getServicio().getName() + " " + abonadoServicioHijo.getAbonado().getTxtTerminal());
        }

        return sincronizado;
    }

    private long milisegundosEntreDosFechas(Date fecDesde, Date fecHasta) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(4000, 0, 1, 0, 0, 0);

        if (fecHasta == null) {
            fecHasta = calendar.getTime();
        }

        return fecHasta.getTime() - fecDesde.getTime();
    }

    private void inicializarFecOperacionServicios(AbonadosCCDTO abonado) {
        if (abonado.getServicios() != null) {
            for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
                abonadoServicioLoop.setFecOperacion(abonadoServicioLoop.getFecDesde());
            }
        }
    }

    private void limpiarFecOperacionServicios(AbonadosCCDTO abonado) {
        if (abonado.getServicios() != null) {
            for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
                abonadoServicioLoop.setFecOperacion(null);
            }
        }
    }

    private void configServiciosOpcionalesAbonadosHijos(AbonadosCCDTO abonado, Map<Long, PaqueteServicioMKDTO> mapServiciosOpcionalesPaquete99)
            throws DataRuleException, DataErrorException {

        if (abonado.getFecInstalacion() != null) {
            // La lista devuelta por el find tiene un tamaño fijo, por tanto paso los datos a una lista editable.
            List<AbonadoServicioCCDTO> abonadoServicioFixed = abonadoServicioCCService.todos(abonado);

            abonado.setServicios(new ArrayList<>());

            for (AbonadoServicioCCDTO abonadoServicioLoop : abonadoServicioFixed) {
                abonado.getServicios().add(abonadoServicioLoop);
            }

            // Asigno a los servicios opcionales el abonado
            if (abonado.getServicios() != null) {
                for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
                    abonadoServicioLoop.setAbonado(abonado);
                }
            }

            List<AbonadosCCDTO> historicoAbonadoList = abonadosCCService.obtenerHistoricoAbonado(abonado);

            if (abonado.getServicios() != null) {

                List<AbonadoServicioCCDTO> listAbonadoServicioBorrar = new ArrayList<>();

                for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {

                    if (mapServiciosOpcionalesPaquete99.containsKey(abonadoServicioLoop.getServicio().getId())) {

                        if (abonadoServicioLoop.getFecDesde().compareTo(abonado.getFecInstalacion()) < 0) {
                            abonadoServicioLoop.setFecDesde(abonado.getFecInstalacion());
                        }

                        if (abonado.getFecBaja() != null && abonadoServicioLoop.getFecHasta() == null) {
                            abonadoServicioLoop.setFecHasta(abonado.getFecBaja());
                        }

                        // Verifico que el servicio ha estado en vigor en fechas que el paquete 99 ha estado en vigor
                        // Se realiza esta verificación porque los servicios del paquete 99 también están asociados a otros paquetes
                        boolean solapeServicioConPaquete99 = false;
                        if (historicoAbonadoList != null && !historicoAbonadoList.isEmpty()) {
                            for (AbonadosCCDTO historicoAbonado : historicoAbonadoList) {
                                solapeServicioConPaquete99 = historicoAbonado.getPaquete().getId() == 99
                                        && solapeRangoFechas(abonadoServicioLoop.getFecDesde(), abonadoServicioLoop.getFecHasta(),
                                                historicoAbonado.getFecDesde(), historicoAbonado.getFecHasta());

                                if (solapeServicioConPaquete99) {
                                    break;
                                }
                            }
                        }

                        if (!solapeServicioConPaquete99) {
                            listAbonadoServicioBorrar.add(abonadoServicioLoop);
                        }
                    } else {
                        listAbonadoServicioBorrar.add(abonadoServicioLoop);
                    }
                }

                for (AbonadoServicioCCDTO abonadoServicioLoop : listAbonadoServicioBorrar) {
                    abonado.getServicios().remove(abonadoServicioLoop);
                }
            }
        }
    }

    private void configServiciosOpcionalesAbonadoPadre(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        // La lista devuelta por el find tiene un tamaño fijo, por tanto paso los datos a una lista editable.
        List<AbonadoServicioCCDTO> abonadoServicioFixed = abonadoServicioCCService.todos(abonado);

        abonado.setServicios(new ArrayList<>());

        if (abonadoServicioFixed != null) {
            for (AbonadoServicioCCDTO abonadoServicioLoop : abonadoServicioFixed) {
                abonado.getServicios().add(abonadoServicioLoop);
            }

            for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
                abonadoServicioLoop.setAbonado(abonado);
            }
        }
    }

    private AbonadosCCDTO findAbonadoPadre(long codAbonadoPadre) throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonadoPadre;

        try {
            abonadoPadre = abonadosCCService.findById(new AbonadosCCDTO(codAbonadoPadre));
        } catch (NumberFormatException | DataRuleException | DataErrorException e) {
            throw new DataErrorException("Abonado padre con id " + codAbonadoPadre + " no encontrado", e);
        }

        configServiciosOpcionalesAbonadoPadre(abonadoPadre);
        abonadoPadre.setServiciosBorrados(new ArrayList<>());
        return abonadoPadre;
    }

    private List<AbonadosCCDTO> findAbonadosHijos(AbonadosCCDTO abonadoPadre, boolean buscarPorCliente,
            Map<Long, PaqueteServicioMKDTO> mapServiciosOpcionalesPaquete99) throws DataRuleException, DataErrorException {
        List<AbonadosCCDTO> listAbonadosHijos = new ArrayList<>();

        if (buscarPorCliente) {
            AbonadosCCDTO abonadoFind = new AbonadosCCDTO();
            abonadoFind.setCliente(abonadoPadre.getCliente());
            List<AbonadosCCDTO> listAbonadosFind = abonadosCCService.find(abonadoFind);

            if (listAbonadosFind != null) {
                for (AbonadosCCDTO abonadoLoop : listAbonadosFind) {
                    if (StringUtils.equals(abonadoPadre.getId().toString(), StringUtils.trim(abonadoLoop.getTxtAlias()))) {
                        configServiciosOpcionalesAbonadosHijos(abonadoLoop, mapServiciosOpcionalesPaquete99);
                        listAbonadosHijos.add(abonadoLoop);
                    }
                }
            }
        } else {
            AbonadosCCDTO abonadoFind = new AbonadosCCDTO();
            abonadoFind.setTxtAlias(abonadoPadre.getId().toString());
            List<AbonadosCCDTO> listAbonadosFind = abonadosCCService.find(abonadoFind);

            if (listAbonadosFind != null) {
                for (AbonadosCCDTO abonadoLoop : listAbonadosFind) {
                    configServiciosOpcionalesAbonadosHijos(abonadoLoop, mapServiciosOpcionalesPaquete99);
                    listAbonadosHijos.add(abonadoLoop);
                }
            }
        }

        return listAbonadosHijos;
    }

    /*
     * Valida que los abonados hijos pertenezcan al mismo cliente
     */
    private void validarCliente(AbonadosCCDTO abonadoPadre, List<AbonadosCCDTO> listAbonadosHijos) throws DataErrorException {
        StringBuilder error = new StringBuilder();

        for (AbonadosCCDTO abonadoLoop : listAbonadosHijos) {
            if (!abonadoPadre.getCliente().getId().equals(abonadoLoop.getCliente().getId())) {
                if (!error.toString().isEmpty()) {
                    error.append(" ---- ");
                }
                error.append("El abonado " + abonadoLoop.getTxtTerminal() + " pertenece al cliente " + abonadoLoop.getCliente().getId());
            }
        }

        if (!error.toString().isEmpty()) {
            throw new DataErrorException(
                    "El abonado padre " + abonadoPadre.getTxtTerminal() + " que pertenece al cliente " + abonadoPadre.getCliente().getId()
                            + " tiene asociado al menos un hijo que pertenece a otro/s cliente/s: ---- " + error.toString());
        }
    }

    private Map<Long, PaqueteServicioMKDTO> mapServiciosOpcionalesPaquete(PaquetesMKDTO paquete) throws DataRuleException, DataErrorException {
        Map<Long, PaqueteServicioMKDTO> mapServiciosPaquete = new TreeMap<>();

        PaqueteServicioMKDTO paqueteServicio = new PaqueteServicioMKDTO();
        paqueteServicio.setPaquete(paquete);

        List<PaqueteServicioMKDTO> listServiciosPaquete;
        listServiciosPaquete = paqueteServiciosMKService.find(paqueteServicio);

        for (PaqueteServicioMKDTO paqueteServicioLoop : listServiciosPaquete) {
            if (paqueteServicioLoop.getbIndOpcional()) {
                mapServiciosPaquete.put(paqueteServicioLoop.getServicio().getId(), paqueteServicioLoop);
            }
        }

        return mapServiciosPaquete;
    }

    private Map<Long, PaqueteServicioMKDTO> mapServiciosOpcionalesAbonadoPadre(AbonadosCCDTO abonadoPadre)
            throws DataRuleException, DataErrorException {
        Map<Long, PaqueteServicioMKDTO> mapServiciosPaquete = new TreeMap<>();

        List<AbonadosCCDTO> listHistoricoAbonado = abonadosCCService.obtenerHistoricoAbonado(abonadoPadre);

        for (AbonadosCCDTO abonadoLoop : listHistoricoAbonado) {
            PaqueteServicioMKDTO paqueteServicio = new PaqueteServicioMKDTO();
            paqueteServicio.setPaquete(abonadoLoop.getPaquete());

            List<PaqueteServicioMKDTO> listServiciosPaquete;
            listServiciosPaquete = paqueteServiciosMKService.find(paqueteServicio);

            for (PaqueteServicioMKDTO paqueteServicioLoop : listServiciosPaquete) {
                if (paqueteServicioLoop.getbIndOpcional() && !mapServiciosPaquete.containsKey(paqueteServicioLoop.getServicio().getId())) {
                    mapServiciosPaquete.put(paqueteServicioLoop.getServicio().getId(), paqueteServicioLoop);
                }
            }
        }

        return mapServiciosPaquete;
    }

    private void validarServicios(String txtTerminalAbonadoPadre, String txtPaqueteAbonadoPadre, MapServiciosOpcionales mapServiciosOpcionalesHijos,
            Map<Long, PaqueteServicioMKDTO> mapServiciosOpcionalesPaquetePadre) throws DataErrorException {
        Map<String, Boolean> serviciosHijosEnPaquetePadre = new TreeMap<>();

        for (Entry<String, AbonadoServicioCCDTO> entryLoop : mapServiciosOpcionalesHijos.entrySet()) {
            AbonadoServicioCCDTO abonadoServicioHijo = entryLoop.getValue();

            if (!serviciosHijosEnPaquetePadre.containsKey(abonadoServicioHijo.getAbonado().getTxtTerminal())) {
                serviciosHijosEnPaquetePadre.put(abonadoServicioHijo.getAbonado().getTxtTerminal(), false);
            }

            if (mapServiciosOpcionalesPaquetePadre.containsKey(abonadoServicioHijo.getServicio().getId())) {
                serviciosHijosEnPaquetePadre.replace(abonadoServicioHijo.getAbonado().getTxtTerminal(), true);
            }
        }

        StringBuilder error = new StringBuilder();

        for (Entry<String, Boolean> entryLoop : serviciosHijosEnPaquetePadre.entrySet()) {
            if (entryLoop.getValue().equals(Boolean.FALSE)) {
                if (!error.toString().isEmpty()) {
                    error.append(" ---- ");
                }
                error.append("Abonado " + entryLoop.getKey());
            }
        }

        if (!error.toString().isEmpty()) {
            throw new DataErrorException("El paquete " + txtPaqueteAbonadoPadre + " asignado al abonado " + txtTerminalAbonadoPadre
                    + " no contiene ningún servicio de los abonados hijos: ---- " + error.toString());
        }
    }

    private void validarSolapeAbonadoServicio(AbonadosCCDTO abonado) throws DataErrorException {
        StringBuilder error = new StringBuilder();

        if (abonado.getServicios() != null) {
            for (int vIndex1 = 0; vIndex1 < abonado.getServicios().size(); vIndex1++) {
                for (int vIndex2 = vIndex1 + 1; vIndex2 < abonado.getServicios().size(); vIndex2++) {
                    if (solapeAbonadoServicio(abonado.getServicios().get(vIndex1), abonado.getServicios().get(vIndex2))) {
                        if (!error.toString().isEmpty()) {
                            error.append(" ---- ");
                        }
                        error.append("El servicio " + abonado.getServicios().get(vIndex1).getTxtConcepto() + " ("
                                + abonado.getServicios().get(vIndex1).getFecDesde() + "-" + abonado.getServicios().get(vIndex1).getFecHasta() + ")"
                                + " se solapa con el servicio " + abonado.getServicios().get(vIndex2).getTxtConcepto() + " ("
                                + abonado.getServicios().get(vIndex2).getFecDesde() + "-" + abonado.getServicios().get(vIndex2).getFecHasta() + ")");
                    }
                }
            }
        }

        if (!error.toString().isEmpty()) {
            throw new DataErrorException("No se puede asociar servicios al abonado " + abonado.getTxtTerminal() + " perteneciente al cliente "
                    + abonado.getCliente().getId() + " ya que hay al menos dos servicios que se solapan: ---- " + error.toString());
        }
    }

    private boolean solapeAbonadoServicio(AbonadoServicioCCDTO abonadoServicio1, AbonadoServicioCCDTO abonadoServicio2) {
        if (abonadoServicio1.getServicio().getId().equals(abonadoServicio2.getServicio().getId())) {
            return solapeRangoFechas(abonadoServicio1.getFecDesde(), abonadoServicio1.getFecHasta(), abonadoServicio2.getFecDesde(),
                    abonadoServicio2.getFecHasta());
        } else {
            return false;
        }
    }

    private boolean solapeRangoFechas(Date fecDesde1, Date fecHasta1, Date fecDesde2, Date fecHasta2) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(4000, 0, 1, 0, 0, 0);

        if (fecHasta1 == null) {
            fecHasta1 = calendar.getTime();
        }

        if (fecHasta2 == null) {
            fecHasta2 = calendar.getTime();
        }

        return !(fecHasta2.compareTo(fecDesde1) <= 0 || fecDesde2.compareTo(fecHasta1) >= 0);
    }

    private Date fecDesdePeriodoNoFacturado(long clienteId) throws DataRuleException, DataErrorException {
        Date minFecDesdeIndFacturado0 = null;
        Date maxFecDesdeIndFacturado1 = null;
        List<ClientesBIDTO> listClientes = clientesBIService.find(new ClientesBIDTO(clienteId));

        for (ClientesBIDTO clienteLoop : listClientes) {
            if (clienteLoop.getIndFacturado() == 1
                    && (maxFecDesdeIndFacturado1 == null || clienteLoop.getFecDesde().compareTo(maxFecDesdeIndFacturado1) > 0)) {
                maxFecDesdeIndFacturado1 = clienteLoop.getFecDesde();
            }
        }

        for (ClientesBIDTO clienteLoop : listClientes) {
            if (clienteLoop.getIndFacturado() == 0) {
                if (minFecDesdeIndFacturado0 == null) {
                    minFecDesdeIndFacturado0 = clienteLoop.getFecDesde();
                } else {
                    if (clienteLoop.getFecDesde().compareTo(minFecDesdeIndFacturado0) < 0
                            && (maxFecDesdeIndFacturado1 == null || clienteLoop.getFecDesde().compareTo(maxFecDesdeIndFacturado1) > 0)) {
                        minFecDesdeIndFacturado0 = clienteLoop.getFecDesde();
                    }
                }
            }
        }

        if (minFecDesdeIndFacturado0 == null) {
            throw new DataErrorException("No se ha encontrado un periodo no facturado para el cliente " + clienteId);
        }

        return minFecDesdeIndFacturado0;
    }
}
