package es.gossan.mq.itx.personalize.parlem.salesforce.connector;

import java.util.Arrays;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.direccion.DireccionCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.common.utils.validate.EmailValidator;
import es.gossan.it.salesforce.client.SalesForceDataException;
import es.gossan.it.salesforce.client.api.parlem.CustomersApiParlem;
import es.gossan.it.salesforce.client.model.TokenDTO;
import es.gossan.it.salesforce.client.model.parlem.CustomerCreaterResponseDTO;
import es.gossan.it.salesforce.client.model.parlem.CustomerDTO;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.co.CarteraCOService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.salesforce.connector.SalesforceAuthenticationConnector;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class SalesforceParlemConnector {

    private static final String TRADE_SONNET = "Sonnet";
    private static final String TRADE_TECNOSO = "Tecnoso";
    private static final String TRADE_LEMON = "Lemon";
    private static final String TRADE_PARLEM = "Parlem";
    private static final String TRADE_APROOP = "Aproop";
    private static final String TRADE_WICAT = "WiCat";
    private static final String TRADE_XARTIC = "Xartic";
    private static final String TRADE_ENERGIA = "Energia";

    private static final int SERIE_RESIDENCIAL_ID = 1;
    private static final int SERIE_EMPRESA_PARLEM_ID = 2;
    private static final int SERIE_EMPRESA_LEMON_ID = 3;
    private static final int SERIE_TECNOSO_ID = 4;
    private static final int SERIE_SONNET_ID = 5;
    private static final int SERIE_APROOP_ID = 6;
    private static final int SERIE_WICAT_ID = 7;
    private static final int SERIE_XARTIC_ID = 8;
    private static final int SERIE_ENERGIA_ID = 9;

    private CarteraCOService carteraCOService;
    private AbonadosCCService abonadosCCService;
    private SalesforceAuthenticationConnector authenticationService;
    private CustomersApiParlem customersApiParlem = null;

    @Autowired
    public SalesforceParlemConnector(SalesforceAuthenticationConnector authenticationService, CarteraCOService carteraCOService,
            AbonadosCCService abonadosCCService) {
        this.authenticationService = authenticationService;
        this.carteraCOService = carteraCOService;
        this.abonadosCCService = abonadosCCService;
        this.customersApiParlem = new CustomersApiParlem();
    }

    private void configEmail(ClienteCCDTO cliente, CustomerDTO customer) {
        Optional<String> mail = Arrays.stream(UtilsEnum.instance.tokenizer(cliente.getTxtEmail())).filter(m -> EmailValidator.instance.validarMail(m))
                .findFirst();
        customer.setBillingEmail(mail.orElse(""));
        customer.setEmail(customer.getBillingEmail());
    }

    private void configAddresses(ClienteCCDTO cliente, CustomerDTO customer) throws DataErrorException {
        DireccionCCDTO direccionFacturacion = null;

        for (DireccionClienteCCDTO direccionCliente : cliente.getDirecciones()) {
            if (direccionCliente.getDireccion().getTipoDireccion().getId() == TipoDireccionEnum.FACTURACION.getValor()) {
                direccionFacturacion = direccionCliente.getDireccion();
                break;
            }
        }

        if (direccionFacturacion == null) {
            throw new DataErrorException("Dirección de facturación no encontrada");
        }

        customer.setBillingState(direccionFacturacion.getLocalidad().getProvinciaGEDTO().getName());
        customer.setBillingStreet(direccionFacturacion.getTxtCalle());
        customer.setBillingPostalCode(direccionFacturacion.getCodPostal());
        customer.setBillingCity(direccionFacturacion.getLocalidad().getName());
        customer.setBillingCountry(direccionFacturacion.getLocalidad().getPaisGEDTO().getName());

        customer.setShippingState(customer.getBillingState());
        customer.setShippingStreet(customer.getBillingStreet());
        customer.setShippingPostalCode(customer.getBillingPostalCode());
        customer.setShippingCity(customer.getBillingCity());
        customer.setShippingCountry(customer.getBillingCountry());
    }

    public void configTrademarkTradycompany(ClienteCCDTO cliente, CustomerDTO customer) throws DataErrorException {
        if (cliente.getNumSerie() == null) {
            throw new DataErrorException("Serie no establecida");
        }

        if (cliente.getNumSerie().getId() == SERIE_RESIDENCIAL_ID || cliente.getNumSerie().getId() == SERIE_EMPRESA_PARLEM_ID) {
            customer.setTrademark(TRADE_PARLEM);
            customer.setTradecompany(TRADE_PARLEM);
        } else if (cliente.getNumSerie().getId() == SERIE_EMPRESA_LEMON_ID) {
            customer.setTrademark(TRADE_LEMON);
            customer.setTradecompany(TRADE_LEMON);
        } else if (cliente.getNumSerie().getId() == SERIE_TECNOSO_ID) {
            customer.setTrademark(TRADE_PARLEM);
            customer.setTradecompany(TRADE_TECNOSO);
        } else if (cliente.getNumSerie().getId() == SERIE_SONNET_ID) {
            customer.setTrademark(TRADE_PARLEM);
            customer.setTradecompany(TRADE_SONNET);
        } else if (cliente.getNumSerie().getId() == SERIE_APROOP_ID) {
            customer.setTrademark(TRADE_APROOP);
            customer.setTradecompany(TRADE_APROOP);
        } else if (cliente.getNumSerie().getId() == SERIE_WICAT_ID) {
            customer.setTrademark(TRADE_WICAT);
            customer.setTradecompany(TRADE_PARLEM);
        } else if (cliente.getNumSerie().getId() == SERIE_XARTIC_ID) {
            customer.setTrademark(TRADE_XARTIC);
            customer.setTradecompany(TRADE_PARLEM);
        } else if (cliente.getNumSerie().getId() == SERIE_ENERGIA_ID) {
            customer.setTrademark(TRADE_ENERGIA);
            customer.setTradecompany(TRADE_PARLEM);
        } else {
            throw new DataErrorException("Serie no válida");
        }
    }

    public void createUpdateCustomerParlem(ClienteCCDTO cliente) throws DataErrorException {
        CustomerDTO customer = new CustomerDTO();

        customer.setGossanId(cliente.getId().toString());
        customer.setFirstName(cliente.getTxtNombre());

        configLastName(cliente, customer);

        customer.setFiscalIdNumber(cliente.getTxtIndfiscal());
        customer.setPhone1(cliente.getTxtNumtelf1() != null ? cliente.getTxtNumtelf1() : "");
        customer.setPhone2(cliente.getTxtNumtelf2() != null ? cliente.getTxtNumtelf2() : "");
        customer.setBirthdate(cliente.getFecNacimiento());

        configEmail(cliente, customer);

        configGender(cliente, customer);

        configAddresses(cliente, customer);

        configClientType(cliente, customer);

        configBankAccountLastDigits(cliente, customer);

        customer.setCompany("");
        customer.setPaperBilling(cliente.getTipoImpresion().getId() == 1);

        configDebt(cliente, customer);

        configTrademarkTradycompany(cliente, customer);

        configStatus(cliente, customer);

        TokenDTO token = authenticationService.login();

        CustomerCreaterResponseDTO response;

        try {
            response = customersApiParlem.createUpdate(token, customer);
        } catch (SalesForceDataException e) {
            throw new DataErrorException(e.getMessage(), e);
        }

        if (StringUtils.isNoneBlank(response.getErrorCode())) {
            throw new DataErrorException("Code: " + response.getErrorCode() + " Message: " + response.getMessage());
        }
    }

    private void configStatus(ClienteCCDTO cliente, CustomerDTO customer) throws DataErrorException {
        AbonadosCCDTO filter = new AbonadosCCDTO();
        filter.setCliente(cliente);

        List<AbonadosCCDTO> listAbonado;

        try {
            listAbonado = this.abonadosCCService.find(filter);
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }

        boolean activo = false;

        if (listAbonado != null && !listAbonado.isEmpty()) {

            GregorianCalendar gc = new GregorianCalendar();

            for (AbonadosCCDTO abonadoLoop : listAbonado) {
                if (abonadoLoop.getFecBaja() == null || gc.getTime().compareTo(abonadoLoop.getFecBaja()) < 0) {
                    activo = true;
                    break;
                }
            }
        }

        if (activo) {
            customer.setStatus("Active");
        } else {
            customer.setStatus("Inactive");
        }
    }

    private void configBankAccountLastDigits(ClienteCCDTO cliente, CustomerDTO customer) {
        if (cliente.getFormapago().getCodN19() > 0 && StringUtils.isNoneBlank(cliente.getTxtNumformatopago())) {
            customer.setBankAccountLastDigits(cliente.getTxtNumformatopago().substring(cliente.getTxtNumformatopago().length() - 4));
        } else {
            customer.setBankAccountLastDigits("");
        }
    }

    private void configClientType(ClienteCCDTO cliente, CustomerDTO customer) {
        if (cliente.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            customer.setClientType("Company");
        } else {
            customer.setClientType("Particular");
        }
    }

    private void configLastName(ClienteCCDTO cliente, CustomerDTO customer) {
        customer.setLastName("");

        if (StringUtils.isNoneBlank(cliente.getTxtApellido()))
            customer.setLastName(cliente.getTxtApellido());

        if (StringUtils.isNoneBlank(cliente.getTxtLastApellido())) {
            if (StringUtils.isNoneBlank(customer.getLastName()))
                customer.setLastName(customer.getLastName() + " ");

            customer.setLastName(customer.getLastName() + cliente.getTxtLastApellido());
        }
    }

    private void configGender(ClienteCCDTO cliente, CustomerDTO customer) {
        if (cliente.getIndGenero() != null) {
            if (cliente.getIndGenero() == 1) {
                customer.setGender("Male");
            } else if (cliente.getIndGenero() == 2) {
                customer.setGender("Female");
            } else {
                customer.setGender("Indeterminate");
            }
        } else {
            customer.setGender("Indeterminate");
        }
    }

    private void configDebt(ClienteCCDTO cliente, CustomerDTO customer) throws DataErrorException {
        Double deuda;
        try {
            deuda = carteraCOService.deudaTotalCliente(cliente);
        } catch (DataRuleException e) {
            throw new DataErrorException(e.getMessage(), e);
        }

        customer.setDebt(deuda != null && deuda > 0);
        customer.setDebtAmount(deuda != null ? deuda : 0);
    }
}
