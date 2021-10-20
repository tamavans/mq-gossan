package es.gossan.mq.it.thirdparties.masmovil.legacy.connector;

import java.net.URLEncoder;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
import es.gossan.common.dto.app.it.telefonia.masmovil.MasMovilConstantes;
import es.gossan.common.dto.app.it.telefonia.movil.BonoDTO;
import es.gossan.common.dto.app.it.telefonia.movil.ClienteTelfoniaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.LineaTelefonicaDTO;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.formatters.DireccionFormatter;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.mq.it.connector.TokenGosServiceConnector;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.ge.PaisGEService;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("masMovilLegacyConnector")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class MasMovilConnectorImpl implements PhoneAPIConnector {

    @Autowired
    private TokenGosServiceConnector tokenGosServiceConnector;
    @Autowired
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;
    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    private PaisGEService paisGEService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    private SimpleDateFormat gossanDateFormat = new SimpleDateFormat(GosFormatter.Date.DATE_FORMAT);
    private SimpleDateFormat masmovilDateFormat = new SimpleDateFormat(MasMovilConstantes.Formatos.FECHA_PORTABILIDAD);

    public MasMovilConnectorImpl() {
    }

    public HttpHeaders httpHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.add(Constantes.Header.TOKEN_ID, tokenGosServiceConnector.getToken());
        return headers;
    }

    @Override
    public String createCustomer(ClienteCCDTO cliente) throws DataErrorException {

        try {
            ClienteTelfoniaDTO entity = new ClienteTelfoniaDTO();
            if (cliente.getTipoIdentificador() != null && cliente.getTipoIdentificador().getId() != null) {
                switch (TipoIdentificacionEnum.inverse(cliente.getTipoIdentificador().getId())) {
                    case CIF:
                        entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.CIF.getValue());
                        break;
                    case DNI:
                    case DNI_SIN_VALIDAR:
                        entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.DNI.getValue());
                        break;
                    case NIE:
                        entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.NIE.getValue());
                        break;
                    case NIF:
                        entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.NIF.getValue());
                        break;
                    case PASAPORTE:
                        entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.PAS.getValue());
                        break;
                    default:
                        entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.DNI.getValue());
                }
            } else {
                entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.DNI.getValue());
            }
            entity.setFiscalId(cliente.getTxtIndfiscal());
            entity.setName(cliente.getName());

            entity.setEmailAddress(cliente.getTxtEmail());
            entity.setContactPhone(cliente.getTxtNumtelf1());
            entity.setContactMobile(cliente.getTxtDesctelf2());
            entity.setContactFax(cliente.getTxtNumfax());
            entity.setContactName(cliente.getName());

            if (cliente.getDireccion() != null) {
                if (!StringUtils.isBlank(cliente.getDireccion().getLocalidad().getPaisGEDTO().getCodIso())) {
                    entity.setAddressCountry(cliente.getDireccion().getLocalidad().getPaisGEDTO().getCodIso());
                }
                entity.setAddressCity(cliente.getDireccion().getLocalidad().getName());
                entity.setAddressPostalCode(cliente.getDireccion().getCodPostal());
                entity.setAddressStreet(DireccionFormatter.generarCalle(cliente.getDireccion()));
            }

            try {
                String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/customer/").toString();
                ResponseEntity<ClienteTelfoniaDTO> response = restTemplate.postForEntity(url,
                        new HttpEntity<ClienteTelfoniaDTO>(entity, httpHeaders()), ClienteTelfoniaDTO.class);

                String customerId = response.getBody().getReferencia();

                customerExternalIdPersistir(cliente, customerId);

                return customerId;
            } catch (Exception ex) {
                throw new DataErrorException(ex);
            }
        } catch (IllegalStateException ex) {
            throw new DataErrorException(ex);
        }
    }

    /*
     * @Override public void updateCustomer(String refCliente, ClienteCCDTO cliente) throws DataRuleException, DataErrorException {
     * 
     * try { ClienteTelfoniaDTO entity = new ClienteTelfoniaDTO();
     * 
     * entity.setReferencia(refCliente); if (cliente.getTipoIdentificador() != null && cliente.getTipoIdentificador().getId() != null) { switch
     * (TipoIdentificacionEnum.inverse(cliente.getTipoIdentificador().getId())) { case CIF:
     * entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.CIF.getValue()); break; case DNI: case DNI_SIN_VALIDAR:
     * entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.DNI.getValue()); break; case NIE:
     * entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.NIE.getValue()); break; case NIF:
     * entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.NIF.getValue()); break; case PASAPORTE:
     * entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.PAS.getValue()); break; default:
     * entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.DNI.getValue()); } } else {
     * entity.setDocumentType(MasMovilConstantes.TipoDocumentoFiscal.DNI.getValue()); } entity.setFiscalId(cliente.getTxtIndfiscal());
     * entity.setName(cliente.getName());
     * 
     * entity.setEmailAddress(cliente.getTxtEmail()); entity.setContactPhone(cliente.getTxtNumtelf1());
     * entity.setContactMobile(cliente.getTxtDesctelf2()); entity.setContactFax(cliente.getTxtNumfax()); entity.setContactName(cliente.getName());
     * 
     * if (cliente.getDireccion() != null) { if (!StringUtils.isBlank(cliente.getDireccion().getLocalidad().getPaisGEDTO().getCodIso())) {
     * entity.setAddressCountry(cliente.getDireccion().getLocalidad().getPaisGEDTO().getCodIso()); }
     * entity.setAddressCity(cliente.getDireccion().getLocalidad().getName()); entity.setAddressPostalCode(cliente.getDireccion().getCodPostal());
     * entity.setAddressStreet(DireccionFormatter.generarCalle(cliente.getDireccion())); }
     * 
     * try { String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/customer/").toString();
     * restTemplate.exchange(url, HttpMethod.PUT, new HttpEntity<ClienteTelfoniaDTO>(entity, httpHeaders()), Void.class); } catch (Exception ex) { if
     * (ex.getCause() instanceof RuleIOException) throw new DataRuleException(ex.getMessage()); throw new DataErrorException(ex); }
     * 
     * } catch (IllegalStateException ex) { throw new DataErrorException(ex); }
     * 
     * }
     */

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException {
        Optional<ClienteAtributoCCDTO> attribute = customer.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);

        if (attribute.isPresent()) {
            return Optional.of(attribute.get().getValue());
        } else {
            List<ClienteTelfoniaDTO> customerFind = findCustomer(customer);
            if (customerFind.isEmpty()) {
                return Optional.empty();
            } else {
                customerExternalIdPersistir(customer, customerFind.get(0).getReferencia());
                return Optional.of(customerFind.get(0).getReferencia());
            }
        }
    }

    private List<ClienteTelfoniaDTO> findCustomer(ClienteCCDTO cliente) throws DataErrorException {
        try {
            ClienteTelfoniaDTO filterCustomer = new ClienteTelfoniaDTO();
            filterCustomer.setFiscalId(cliente.getTxtIndfiscal());
            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/customer/search").toString();
            ResponseEntity<ClienteTelfoniaDTO[]> responseEntity = restTemplate.postForEntity(url,
                    new HttpEntity<ClienteTelfoniaDTO>(filterCustomer, httpHeaders()), ClienteTelfoniaDTO[].class);
            if (responseEntity.getBody() != null) {
                return Arrays.asList(responseEntity.getBody());
            }
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
        return Collections.emptyList();
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {
        List<LineaTelefonicaDTO> lineas = null;

        Optional<ClienteAtributoCCDTO> clienteAtributoMovilCustomerExternalId = customer
                .getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);

        if (!clienteAtributoMovilCustomerExternalId.isPresent()) {
            throw new DataErrorException("Falta atributo de cliente " + Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);
        }

        LineaTelefonicaDTO filtroLinea = new LineaTelefonicaDTO(customer.getTxtIndfiscal(), msisdn);
        filtroLinea.setReferenciaCliente(clienteAtributoMovilCustomerExternalId.get().getValue());
        lineas = findLine(filtroLinea);
        for (LineaTelefonicaDTO item : lineas)
            if (!"B".equalsIgnoreCase(item.getEstado()))
                return true;

        return false;
    }

    private List<LineaTelefonicaDTO> findLine(LineaTelefonicaDTO dto) throws DataErrorException {
        try {
            HttpEntity<LineaTelefonicaDTO> entity = new HttpEntity<>(dto, httpHeaders());
            ResponseEntity<LineaTelefonicaDTO[]> responseEntity = restTemplate.postForEntity(
                    new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/search").toString(), entity,
                    LineaTelefonicaDTO[].class);
            if (responseEntity.getStatusCodeValue() == 200) {
                if (responseEntity.getBody() != null) {
                    return Arrays.asList(responseEntity.getBody());
                }
            }
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
        return Collections.emptyList();
    }

    @Override
    public Optional<LineInfo> statusLine(LineInfo filter) throws DataErrorException {
        try {
            filter.setStatus(LineInfo.Status.IN_PROGRESS);

            if (filter.getAction().equals(LineInfo.Action.NEW_LINE)) {
                LineaTelefonicaDTO filtroBuscarLineaNueva = new LineaTelefonicaDTO();
                filtroBuscarLineaNueva.setReferenciaCliente(filter.getCustomerId());
                filtroBuscarLineaNueva.setIcc(filter.getIccid());

                List<LineaTelefonicaDTO> list = findLine(filtroBuscarLineaNueva);
                if (list != null && !list.isEmpty()) {
                    LineaTelefonicaDTO linea = list.get(0);
                    filter.setPhone(linea.getTelefono());
                    filter.setStatus(LineInfo.Status.ACTIVE);
                }
            } else if (filter.getAction().equals(LineInfo.Action.PORT_LINE)) {
                LineaTelefonicaDTO lineaEnPortabilidad = consultaDetallePortabilidades(filter.getId());
                if (lineaEnPortabilidad != null) {
                    if (MasMovilConstantes.Estados.Fase.S.name().equals(lineaEnPortabilidad.getIdEstado())) {
                        SimpleDateFormat sdf = new SimpleDateFormat(MasMovilConstantes.Formatos.FECHA_PORTABILIDAD);
                        filter.setPhone(lineaEnPortabilidad.getTelefono());
                        Calendar ventana = Calendar.getInstance();
                        ventana.setTime(sdf.parse(lineaEnPortabilidad.getFechaVentanaCambio()));
                        filter.setPortDate(
                                LocalDate.of(ventana.get(Calendar.YEAR), ventana.get(Calendar.MONTH) + 1, ventana.get(Calendar.DAY_OF_MONTH)));
                        filter.setStatus(LineInfo.Status.ACTIVE);
                    } else if (MasMovilConstantes.Estados.Fase.E.name().equals(lineaEnPortabilidad.getIdEstado())) {
                        filter.setStatus(LineInfo.Status.REJECTED);
                    }
                }
            }

            return Optional.of(filter);
        } catch (ParseException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    /*
     * @Override public void deleteCustomer(String refCliente) throws DataRuleException, DataErrorException {
     * 
     * try { restTemplate.exchange( new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/customer/")
     * .append(URLEncoder.encode(refCliente, "UTF-8")).toString(), // HttpMethod.DELETE, // new HttpEntity<Object>(httpHeaders()), Void.class); }
     * catch (Exception ex) { if (ex.getCause() instanceof RuleIOException) throw new DataRuleException(ex.getMessage()); throw new
     * DataErrorException(ex); } }
     */

    /*
     * @Override public List<TarifaTelefoniaDTO> productos(String refCliente, boolean portabilidad) throws DataRuleException, DataErrorException {
     * 
     * try { ResponseEntity<TarifaTelefoniaDTO[]> responseEntity = restTemplate.exchange( new
     * StringBuilder(tokenGosServiceConnector.getUrl()).append("/exchange/mm/lineas/movil/productos/") .append(URLEncoder.encode(refCliente,
     * "UTF-8")).append(portabilidad ? "/protabilidad" : "").toString(), // HttpMethod.GET, // new HttpEntity<Object>(httpHeaders()),
     * TarifaTelefoniaDTO[].class); if (responseEntity.getBody() != null) { return Arrays.asList(responseEntity.getBody()); } } catch (Exception ex) {
     * if (ex.getCause() instanceof RuleIOException) throw new DataRuleException(ex.getMessage()); throw new DataErrorException(ex); } return null;
     * 
     * }
     */

    /*
     * @Override public List<LineaTelefonicaDTO> lineas(String refCliente) throws DataRuleException, DataErrorException {
     * 
     * try { String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/")
     * .append(URLEncoder.encode(refCliente, "UTF-8")).toString(); ResponseEntity<LineaTelefonicaDTO[]> responseEntity = restTemplate.exchange(url,
     * HttpMethod.GET, new HttpEntity<Object>(httpHeaders()), LineaTelefonicaDTO[].class); if (responseEntity.getBody() != null) { return
     * Arrays.asList(responseEntity.getBody()); } } catch (Exception ex) { if (ex.getCause() instanceof RuleIOException) throw new
     * DataRuleException(ex.getMessage()); throw new DataErrorException(ex); } return null;
     * 
     * }
     */

    @Override
    public Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        // public Optional<String> createNewLine(LineaTelefonicaDTO linea) throws DataErrorException {
        try {
            Optional<ClienteAtributoCCDTO> clienteAtributoMovilCustomerExternalId = cliente
                    .getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);

            if (!clienteAtributoMovilCustomerExternalId.isPresent()) {
                throw new DataErrorException("Falta atributo de cliente " + Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);
            }

            LineaTelefonicaDTO linea = new LineaTelefonicaDTO(abonado.getCliente().getTxtIndfiscal(), abonado.getTxtTerminal());

            linea.setReferenciaCliente(clienteAtributoMovilCustomerExternalId.get().getValue());
            linea.setIcc(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_ICCID));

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

            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/new-line").toString();
            restTemplate.postForEntity(url, new HttpEntity<LineaTelefonicaDTO>(linea, httpHeaders()), Void.class);
            return Optional.empty();
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }

    }

    /*
     * @Override public void updateLine(LineaTelefonicaDTO linea) throws DataRuleException, DataErrorException {
     * 
     * try { String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/line").toString();
     * restTemplate.exchange(url, HttpMethod.PUT, new HttpEntity<LineaTelefonicaDTO>(linea, httpHeaders()), Void.class); } catch (Exception ex) { if
     * (ex.getCause() instanceof RuleIOException) throw new DataRuleException(ex.getMessage()); throw new DataErrorException(ex); }
     * 
     * }
     */

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Optional<ClienteAtributoCCDTO> clienteAtributoMovilCustomerExternalId = cliente
                    .getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);

            if (!clienteAtributoMovilCustomerExternalId.isPresent()) {
                throw new DataErrorException("Falta atributo de cliente " + Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);
            }

            LineaTelefonicaDTO linea = new LineaTelefonicaDTO(abonado.getCliente().getTxtIndfiscal(), abonado.getTxtTerminal());
            linea.setReferenciaCliente(clienteAtributoMovilCustomerExternalId.get().getValue());
            linea.setBonos(new ArrayList<>());

            configurarDatosSIMLinea(abonado, linea, abonado.getAttributeMap());

            configurarDatosTitularLinea(abonado, linea, abonado.getAttributeMap());

            configurarTarifaYBonosLinea(abonado, linea);

            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/port-line").toString();
            ResponseEntity<String> response = restTemplate.postForEntity(url, new HttpEntity<LineaTelefonicaDTO>(linea, httpHeaders()), String.class);
            return Optional.of(response.getBody());
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    /*
     * @Override public List<CodDescDTO> listadoOperadores(String refClientes) throws DataRuleException, DataErrorException { try { String url = new
     * StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/port-operadores/") .append(URLEncoder.encode(refClientes,
     * "UTF-8")).toString(); ResponseEntity<CodDescDTO[]> responseEntity = restTemplate.exchange(url, HttpMethod.GET, new
     * HttpEntity<Object>(httpHeaders()), CodDescDTO[].class); if (responseEntity.getBody() != null) { return Arrays.asList(responseEntity.getBody());
     * } } catch (Exception ex) { if (ex.getCause() instanceof RuleIOException) throw new DataRuleException(ex.getMessage()); throw new
     * DataErrorException(ex); } return null; }
     */

    /*
     * @Override public List<LineaTelefonicaDTO> consultaPortabilidades(LineaTelefonicaDTO dto) throws DataRuleException, DataErrorException {
     * 
     * try { String url = new
     * StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/consulta-portabilidades").toString();
     * ResponseEntity<LineaTelefonicaDTO[]> responseEntity = restTemplate.postForEntity(url, new HttpEntity<LineaTelefonicaDTO>(dto, httpHeaders()),
     * LineaTelefonicaDTO[].class); if (responseEntity.getBody() != null) { return Arrays.asList(responseEntity.getBody()); } } catch (Exception ex) {
     * if (ex.getCause() instanceof RuleIOException) throw new DataRuleException(ex.getMessage()); throw new DataErrorException(ex); } return null; }
     */

    private LineaTelefonicaDTO consultaDetallePortabilidades(String contrato) throws DataErrorException {

        if (!StringUtils.isBlank(contrato)) {
            try {
                String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/port/detail/")
                        .append(URLEncoder.encode(contrato, "UTF-8")).toString();
                ResponseEntity<LineaTelefonicaDTO> responseEntity = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                        LineaTelefonicaDTO.class);
                if (responseEntity.getBody() != null) {
                    return responseEntity.getBody();
                }
            } catch (Exception ex) {
                throw new DataErrorException(ex);
            }
        }
        return null;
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

    @Override
    public boolean existsCustomerId(ClienteCCDTO customer) throws DataErrorException {
        Optional<ClienteAtributoCCDTO> externalID = customer.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);

        return (externalID.isPresent() && StringUtils.isNotBlank(externalID.get().getValue()));
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, List<ServicioMasMovilPRDTO>> serviciosDisponibles = null;
        try {
            serviciosDisponibles = serviciosContratablesMasMovil.serviciosDisponibles();
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
        for (AbonadoServicioCCDTO servicio : serviciosContratados) {
            if (serviciosDisponibles.containsKey(servicio.getServicio().getId()))
                return true;
        }
        return false;
    }

    @Override
    public void updateLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("No implementado");
    }

    @Override
    public void changeHolder(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        // No hacemos nada
    }

    private void customerExternalIdPersistir(ClienteCCDTO customer, String movilCustomerExternalId) throws DataErrorException {
        try {
            if (customer.getId() != null) {
                ClienteAtributoCCDTO attrCustomerExternalId = new ClienteAtributoCCDTO(customer);
                attrCustomerExternalId.setAtributo(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID));
                attrCustomerExternalId.setValue(movilCustomerExternalId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                customer.addAtribute(attrCustomerExternalId);
            }
        } catch (DataRuleException | DataErrorException e) {
            throw new DataErrorException(e);
        }
    }
}
