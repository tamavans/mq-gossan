package es.gossan.mq.it.thirdparties.masmovil.legacy.actions;

import java.text.ParseException;
import java.text.SimpleDateFormat;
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
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
import es.gossan.common.dto.app.it.telefonia.masmovil.MasMovilConstantes;
import es.gossan.common.dto.app.it.telefonia.movil.BonoDTO;
import es.gossan.common.dto.app.it.telefonia.movil.ClienteTelfoniaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.LineaTelefonicaDTO;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.ExtractMessageException;
import es.gossan.mq.it.data.ge.PaisGEService;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.masmovil.legacy.connector.MasMovilLegacyConnector;

@Component("legacyAltaLineMovilPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AltaLineaMovilPortabilidadImpl implements AltaLineaMovilPortabilidad {

    @Autowired
    private MasMovilLegacyConnector masMovilConnector;
    @Autowired
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    private PaisGEService paisGEService;

    private SimpleDateFormat gossanDateFormat = new SimpleDateFormat(GosFormatter.Date.DATE_FORMAT);
    private SimpleDateFormat masmovilDateFormat = new SimpleDateFormat(MasMovilConstantes.Formatos.FECHA_PORTABILIDAD);

    @Override
    public LineaTelefonicaDTO crear(ClienteTelfoniaDTO cliente, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {

        LineaTelefonicaDTO linea = new LineaTelefonicaDTO(abonado.getCliente().getTxtIndfiscal(), abonado.getTxtTerminal());
        linea.setReferenciaCliente(cliente.getReferencia());
        linea.setBonos(new ArrayList<>());

        validarPortabilidad(abonado.getAttributeMap());

        configurarDatosSIMLinea(abonado, linea, abonado.getAttributeMap());

        configurarDatosTitularLinea(abonado, linea, abonado.getAttributeMap());

        configurarTarifaYBonosLinea(abonado, linea);

        try {
            String idContrato = masMovilConnector.createPortLine(linea);
            linea.setCod(idContrato);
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

    private void crearAtributoEstadoTelefonia(AbonadosCCDTO abonado, String status) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO atributoEnCurso = new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        atributoEnCurso.setName(StringUtils.substring(status, 0, 100));

        abonadosAtributosCCService.persistir(atributoEnCurso);
    }

    private void configurarDatosSIMLinea(AbonadosCCDTO abonado, LineaTelefonicaDTO linea, Map<Long, String> atributosAbonado)
            throws DataErrorException {
        linea.setIcc(atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
        linea.setTelefono(abonado.getTxtTerminal());

        if (esPortabilidadLineaPrepago(atributosAbonado)) {
            String iccDonante = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE);
            linea.setIcc_origen(iccDonante);
            linea.setTipo(MasMovilConstantes.TipoTarjeta.PREPAGO); // prepago
        } else {
            linea.setTipo(MasMovilConstantes.TipoTarjeta.POSPAGO); // postpago
        }

        String operadorDonante = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE);
        linea.setOperadorDonante(operadorDonante);
        operadorDonante = null;

        String fechaPortabilidad = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_FEC_PORTABILIDAD);
        try {
            linea.setFechaAlta(masmovilDateFormat.format(gossanDateFormat.parse(fechaPortabilidad)));
        } catch (ParseException e) {
            throw new DataErrorException(e);
        }
        fechaPortabilidad = null;
    }

    private void configurarDatosTitularLinea(AbonadosCCDTO abonado, LineaTelefonicaDTO linea, Map<Long, String> atributosAbonado)
            throws DataRuleException, DataErrorException {
        linea.setTitular(new ClienteTelfoniaDTO());
        if (esOtroElTitularDeLinea(atributosAbonado)) {

            String idFiscalTitular = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_ID);
            linea.getTitular().setContactFiscalId(idFiscalTitular);
            idFiscalTitular = null;

            String tipoFiscalTitular = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_TIPO);
            linea.getTitular().setContactDocumentType(tipoFiscalTitular);
            tipoFiscalTitular = null;

            String nombreTitular = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NOMBRE);
            linea.getTitular().setName(nombreTitular);
            linea.getTitular().setContactName(nombreTitular);
            nombreTitular = null;

            String primerApellidoTitular = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_PRIMER_APELLIDO);
            if (primerApellidoTitular != null && !StringUtils.isBlank(primerApellidoTitular)) {
                linea.getTitular().setContactFamilyName1(primerApellidoTitular);
            }
            primerApellidoTitular = null;

            String segundoApellidoTitular = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_SEGUNDO_APELLIDO);
            if (segundoApellidoTitular != null && !StringUtils.isBlank(segundoApellidoTitular)) {
                linea.getTitular().setContactFamilyName2(segundoApellidoTitular);
            }
            segundoApellidoTitular = null;

            String nacionalidad = atributosAbonado.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NACIONALIDAD);
            if (nacionalidad != null && !StringUtils.isBlank(nacionalidad)) {
                linea.getTitular().setNationality(nacionalidad);
            }
            nacionalidad = null;

        } else {
            linea.getTitular().setFiscalId(abonado.getCliente().getTxtIndfiscal());
            boolean esNacional = true;
            if (abonado.getCliente().getTipoIdentificador() != null && abonado.getCliente().getTipoIdentificador().getId() != null) {

                TipoIdentificacionEnum t = TipoIdentificacionEnum.inverse(abonado.getCliente().getTipoIdentificador().getId());
                if (t != null) {
                    switch (t) {
                        case CIF:
                            linea.getTitular().setContactDocumentType(MasMovilConstantes.TipoDocumentoPortabilidadMasMovil.CIF.name());
                            break;
                        case NIE:
                            esNacional = false;
                            linea.getTitular().setContactDocumentType(MasMovilConstantes.TipoDocumentoPortabilidadMasMovil.NIE.name());
                            break;
                        case PASAPORTE:
                            esNacional = false;
                            linea.getTitular().setContactDocumentType(MasMovilConstantes.TipoDocumentoPortabilidadMasMovil.PAS.name());
                            break;
                        case TARJETA_RESIDENCIA:
                            esNacional = false;
                            linea.getTitular().setContactDocumentType(MasMovilConstantes.TipoDocumentoPortabilidadMasMovil.TAR.name());
                            break;
                        default:
                            linea.getTitular().setContactDocumentType(MasMovilConstantes.TipoDocumentoPortabilidadMasMovil.NIF.name());
                    }
                } else {
                    linea.getTitular().setContactDocumentType(MasMovilConstantes.TipoDocumentoPortabilidadMasMovil.NIF.name());
                }
            } else {
                linea.getTitular().setContactDocumentType(MasMovilConstantes.TipoDocumentoPortabilidadMasMovil.NIF.name());
            }

            linea.getTitular().setContactFiscalId(abonado.getCliente().getTxtIndfiscal());
            linea.getTitular().setName(abonado.getCliente().getTxtNombre());
            linea.getTitular().setContactName(abonado.getCliente().getTxtNombre());

            if (!StringUtils.isBlank(abonado.getCliente().getTxtApellido())) {
                linea.getTitular().setContactFamilyName1(abonado.getCliente().getTxtApellido());

            }
            if (!StringUtils.isBlank(abonado.getCliente().getTxtLastApellido())) {
                linea.getTitular().setContactFamilyName2(abonado.getCliente().getTxtLastApellido());

            }

            if (abonado.getCliente().getNacionalidad() != null && abonado.getCliente().getId() != null && !esNacional) {
                PaisGEDTO pais = paisGEService.findById(abonado.getCliente().getNacionalidad());
                linea.getTitular().setNationality(pais.getCodIso());
            } else {
                linea.getTitular().setNationality("ESP");
            }
        }
    }

    private void configurarTarifaYBonosLinea(AbonadosCCDTO abonado, LineaTelefonicaDTO linea) throws DataRuleException, DataErrorException {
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
    }

    private void validarPortabilidad(Map<Long, String> mapAtributos) throws DataRuleException {
        if (!mapAtributos.containsKey(Constantes.Atributos.Telefonia.MOVIL_ICCID)) {
            throw new DataRuleException("Falta ICCID");
        }
        if (esPortabilidadLineaPrepago(mapAtributos)) {
            String iccDonante = mapAtributos.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE);
            if (iccDonante == null || StringUtils.isBlank(iccDonante))
                throw new DataRuleException("Falta ICCID Donante");
        }

        String operadorDonante = mapAtributos.get(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE);
        if (operadorDonante == null || StringUtils.isBlank(operadorDonante)) {
            throw new DataRuleException("Falta Operador Donante");
        }
        operadorDonante = null;

        String fechaPortabilidad = mapAtributos.get(Constantes.Atributos.Telefonia.MOVIL_FEC_PORTABILIDAD);
        if (fechaPortabilidad == null || StringUtils.isBlank(fechaPortabilidad)) {
            throw new DataRuleException("Falta Fecha portabilidad");
        }
        fechaPortabilidad = null;

        if (esOtroElTitularDeLinea(mapAtributos)) {
            String idFiscalTitular = mapAtributos.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_ID);
            if (idFiscalTitular == null || StringUtils.isBlank(idFiscalTitular)) {
                throw new DataRuleException("Falta Identificador Fiscal Titular");
            }
            idFiscalTitular = null;

            String tipoFiscalTitular = mapAtributos.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_TIPO);
            if (tipoFiscalTitular == null || StringUtils.isBlank(tipoFiscalTitular)) {
                throw new DataRuleException("Falta Tipo Identificador Fiscal Titular");
            }
            tipoFiscalTitular = null;

            String nombreTitular = mapAtributos.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NOMBRE);
            if (nombreTitular == null || StringUtils.isBlank(nombreTitular)) {
                throw new DataRuleException("Falta Nombre Titular");
            }
            nombreTitular = null;
        }
    }

    private boolean esOtroElTitularDeLinea(Map<Long, String> mapAtributos) {
        String otroTitularDeLinea = mapAtributos.get(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR);
        return (otroTitularDeLinea != null && !StringUtils.isBlank(otroTitularDeLinea)
                && (String.valueOf(Constantes.Values.ACTIVE).equalsIgnoreCase(otroTitularDeLinea)
                        || String.valueOf(Constantes.Values.BOOL_YES).equalsIgnoreCase(otroTitularDeLinea)
                        || String.valueOf(Constantes.Values.BOOL_YES_ABRV).equalsIgnoreCase(otroTitularDeLinea)));
    }

    private boolean esPortabilidadLineaPrepago(Map<Long, String> mapAtributos) {
        String prepago = mapAtributos.get(Constantes.Atributos.Telefonia.MOVIL_PREPAGO);
        return (prepago != null && !StringUtils.isBlank(prepago)
                && (String.valueOf(Constantes.Values.ACTIVE).equalsIgnoreCase(prepago)
                        || String.valueOf(Constantes.Values.BOOL_YES).equalsIgnoreCase(prepago)
                        || String.valueOf(Constantes.Values.BOOL_YES_ABRV).equalsIgnoreCase(prepago)));
    }
}
