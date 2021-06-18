package es.gossan.mq.it.thirdparties.masmovil.legacy.connector;

import java.net.URLEncoder;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.it.telefonia.masmovil.MasMovilConstantes;
import es.gossan.common.dto.app.it.telefonia.movil.ClienteTelfoniaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.CodDescDTO;
import es.gossan.common.dto.app.it.telefonia.movil.LineaTelefonicaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.TarifaTelefoniaDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.formatters.DireccionFormatter;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.connector.TokenGosServiceConnector;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Component("masMovilConnector")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class MasMovilConnectorImpl implements MasMovilLegacyConnector {

    @Autowired
    private TokenGosServiceConnector tokenGosServiceConnector;

    @Autowired
    private RestTemplate restTemplate;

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
    public ClienteTelfoniaDTO createCustomer(ClienteCCDTO cliente) throws DataRuleException, DataErrorException {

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
                return response.getBody();
            } catch (Exception ex) {
                if (ex.getCause() instanceof RuleIOException)
                    throw new DataRuleException(ex.getMessage());
                throw new DataErrorException(ex);
            }
        } catch (IllegalStateException ex) {
            throw new DataErrorException(ex);
        }

    }

    @Override
    public void updateCustomer(String refCliente, ClienteCCDTO cliente) throws DataRuleException, DataErrorException {

        try {
            ClienteTelfoniaDTO entity = new ClienteTelfoniaDTO();

            entity.setReferencia(refCliente);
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
                restTemplate.exchange(url, HttpMethod.PUT, new HttpEntity<ClienteTelfoniaDTO>(entity, httpHeaders()), Void.class);
            } catch (Exception ex) {
                if (ex.getCause() instanceof RuleIOException)
                    throw new DataRuleException(ex.getMessage());
                throw new DataErrorException(ex);
            }

        } catch (IllegalStateException ex) {
            throw new DataErrorException(ex);
        }

    }

    @Override
    public List<ClienteTelfoniaDTO> findCustomer(ClienteCCDTO cliente) throws DataRuleException, DataErrorException {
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
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
        return null;
    }

    @Override
    public List<LineaTelefonicaDTO> findLine(LineaTelefonicaDTO dto) throws DataRuleException, DataErrorException {

        try {
            HttpEntity<LineaTelefonicaDTO> entity = new HttpEntity<LineaTelefonicaDTO>(dto, httpHeaders());
            ResponseEntity<LineaTelefonicaDTO[]> responseEntity = restTemplate.postForEntity(
                    new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/search").toString(), entity,
                    LineaTelefonicaDTO[].class);
            if (responseEntity.getStatusCodeValue() == 200) {
                if (responseEntity.getBody() != null) {
                    return Arrays.asList(responseEntity.getBody());
                }
            }
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
        return Collections.emptyList();
    }

    @Override
    public void deleteCustomer(String refCliente) throws DataRuleException, DataErrorException {

        try {
            restTemplate.exchange(
                    new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/customer/")
                            .append(URLEncoder.encode(refCliente, "UTF-8")).toString(), //
                    HttpMethod.DELETE, //
                    new HttpEntity<Object>(httpHeaders()), Void.class);
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public List<TarifaTelefoniaDTO> productos(String refCliente, boolean portabilidad) throws DataRuleException, DataErrorException {

        try {
            ResponseEntity<TarifaTelefoniaDTO[]> responseEntity = restTemplate.exchange(
                    new StringBuilder(tokenGosServiceConnector.getUrl()).append("/exchange/mm/lineas/movil/productos/")
                            .append(URLEncoder.encode(refCliente, "UTF-8")).append(portabilidad ? "/protabilidad" : "").toString(), //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), TarifaTelefoniaDTO[].class);
            if (responseEntity.getBody() != null) {
                return Arrays.asList(responseEntity.getBody());
            }
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
        return null;

    }

    @Override
    public List<LineaTelefonicaDTO> lineas(String refCliente) throws DataRuleException, DataErrorException {

        try {
            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/")
                    .append(URLEncoder.encode(refCliente, "UTF-8")).toString();
            ResponseEntity<LineaTelefonicaDTO[]> responseEntity = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                    LineaTelefonicaDTO[].class);
            if (responseEntity.getBody() != null) {
                return Arrays.asList(responseEntity.getBody());
            }
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
        return null;

    }

    @Override
    public void createNewLine(LineaTelefonicaDTO linea) throws DataRuleException, DataErrorException {

        try {
            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/new-line").toString();
            restTemplate.postForEntity(url, new HttpEntity<LineaTelefonicaDTO>(linea, httpHeaders()), Void.class);
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }

    }

    @Override
    public void updateLine(LineaTelefonicaDTO linea) throws DataRuleException, DataErrorException {

        try {
            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/line").toString();
            restTemplate.exchange(url, HttpMethod.PUT, new HttpEntity<LineaTelefonicaDTO>(linea, httpHeaders()), Void.class);
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }

    }

    @Override
    public String createPortLine(LineaTelefonicaDTO linea) throws DataRuleException, DataErrorException {

        try {
            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/port-line").toString();
            ResponseEntity<String> response = restTemplate.postForEntity(url, new HttpEntity<LineaTelefonicaDTO>(linea, httpHeaders()), String.class);
            return response.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public List<CodDescDTO> listadoOperadores(String refClientes) throws DataRuleException, DataErrorException {
        try {
            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/port-operadores/")
                    .append(URLEncoder.encode(refClientes, "UTF-8")).toString();
            ResponseEntity<CodDescDTO[]> responseEntity = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                    CodDescDTO[].class);
            if (responseEntity.getBody() != null) {
                return Arrays.asList(responseEntity.getBody());
            }
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
        return null;
    }

    @Override
    public List<LineaTelefonicaDTO> consultaPortabilidades(LineaTelefonicaDTO dto) throws DataRuleException, DataErrorException {

        try {
            String url = new StringBuilder(tokenGosServiceConnector.getUrl()).append("/telefonia/mm/lineas/movil/consulta-portabilidades").toString();
            ResponseEntity<LineaTelefonicaDTO[]> responseEntity = restTemplate.postForEntity(url,
                    new HttpEntity<LineaTelefonicaDTO>(dto, httpHeaders()), LineaTelefonicaDTO[].class);
            if (responseEntity.getBody() != null) {
                return Arrays.asList(responseEntity.getBody());
            }
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
        return null;
    }

    @Override
    public LineaTelefonicaDTO consultaDetallePortabilidades(String contrato) throws DataRuleException, DataErrorException {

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
                if (ex.getCause() instanceof RuleIOException)
                    throw new DataRuleException(ex.getMessage());
                throw new DataErrorException(ex);
            }
        }
        return null;
    }

}
