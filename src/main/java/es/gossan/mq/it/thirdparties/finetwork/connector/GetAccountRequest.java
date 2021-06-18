package es.gossan.mq.it.thirdparties.finetwork.connector;

import java.text.SimpleDateFormat;
import java.util.Date;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.common.dto.app.it.telefonia.masmovil.MasMovilConstantes.TipoDocumentoFiscal;
import es.gossan.it.finetwork.client.model.BillingAddress;
import es.gossan.it.finetwork.client.model.CustomersCreateRequest;
import es.gossan.it.finetwork.client.model.Province;
import es.gossan.it.finetwork.client.model.StreetType;
import es.gossan.it.masmovil.client.model.NewLineRequestLineInfo.DocumentTypeEnum;

public enum GetAccountRequest {
    from;

    public CustomersCreateRequest customer(ClienteCCDTO customerGossan) {
        if (customerGossan == null)
            return null;

        CustomersCreateRequest account = new CustomersCreateRequest();

        setFiscalData(customerGossan, account);

        setContactData(customerGossan, account);

        setPayDate(customerGossan, account);

        setBillingAddress(customerGossan, account);

        setOthers(account);

        return account;
    }

    private void setBillingAddress(ClienteCCDTO customerGossan, CustomersCreateRequest customerCreateRequest) {
        BillingAddress billingAddress = new BillingAddress();

        for (DireccionClienteCCDTO direccionCliente : customerGossan.getDirecciones()) {
            if (direccionCliente.getDireccion().getTipoDireccion().getId() == TipoDireccionEnum.FACTURACION.getValor()) {

                billingAddress.setStreet(
                        !StringUtils.isBlank(direccionCliente.getDireccion().getTxtCalle()) ? direccionCliente.getDireccion().getTxtCalle() : "");

                StreetType streetType = new StreetType();
                streetType.setId(0);
                billingAddress.setStreetType(streetType);

                billingAddress.setNumber(
                        !StringUtils.isBlank(direccionCliente.getDireccion().getTxtNumero()) ? direccionCliente.getDireccion().getTxtNumero() : "");

                billingAddress.setFloor(
                        !StringUtils.isBlank(direccionCliente.getDireccion().getTxtPlanta()) ? direccionCliente.getDireccion().getTxtPlanta() : "");

                billingAddress.setDoor(
                        !StringUtils.isBlank(direccionCliente.getDireccion().getTxtPuerta()) ? direccionCliente.getDireccion().getTxtPuerta() : "");

                billingAddress.setRegion("");

                billingAddress.setCity(!StringUtils.isBlank(direccionCliente.getDireccion().getLocalidad().getName())
                        ? direccionCliente.getDireccion().getLocalidad().getName()
                        : "");

                billingAddress.setCp(
                        !StringUtils.isBlank(direccionCliente.getDireccion().getCodPostal()) ? direccionCliente.getDireccion().getCodPostal() : "");

                billingAddress.setType("");

                Province province = new Province();
                province.setId(direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getId() != null
                        ? direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getId().intValue() - 1
                        : 0);

                billingAddress.setProvince(province);

                customerCreateRequest.setBillingAddress(billingAddress);
                break;
            }
        }

    }

    private void setOthers(CustomersCreateRequest customerCreateRequest) {
        customerCreateRequest.setStatus(true);
        customerCreateRequest.setStartDate(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
    }

    private void setPayDate(ClienteCCDTO customerGossan, CustomersCreateRequest customerCreateRequest) {
        customerCreateRequest.setIban(!StringUtils.isBlank(customerGossan.getTxtNumformatopago()) ? customerGossan.getTxtNumformatopago() : "");
    }

    private void setContactData(ClienteCCDTO customerGossan, CustomersCreateRequest customerCreateRequest) {
        customerCreateRequest.setEmail(!StringUtils.isBlank(customerGossan.getTxtEmail()) ? customerGossan.getTxtEmail() : "");

        if (!StringUtils.isBlank(customerGossan.getTxtNumtelf1()))
            customerCreateRequest.setPhone(customerGossan.getTxtNumtelf1());
        else if (!StringUtils.isBlank(customerGossan.getTxtNumtelf2()))
            customerCreateRequest.setPhone(customerGossan.getTxtNumtelf2());
        else
            customerCreateRequest.setPhone("");
    }

    private void setFiscalData(ClienteCCDTO customerGossan, CustomersCreateRequest customersCreateRequest) {

        customersCreateRequest.setName(!StringUtils.isBlank(customerGossan.getTxtNombre()) ? customerGossan.getTxtNombre() : "");
        customersCreateRequest.setFirstLastname(!StringUtils.isBlank(customerGossan.getTxtApellido()) ? customerGossan.getTxtApellido() : "");
        customersCreateRequest
                .setSecondLastname(!StringUtils.isBlank(customerGossan.getTxtLastApellido()) ? customerGossan.getTxtLastApellido() : "");
        customersCreateRequest
                .setIdentificationDocument(!StringUtils.isBlank(customerGossan.getTxtIndfiscal()) ? customerGossan.getTxtIndfiscal() : "");

        if (customerGossan.getTipoIdentificador().getId() == TipoDocumentoFiscal.CIF.getValue()) {
            customersCreateRequest.setIdentificationType(DocumentTypeEnum.CIF.name());
        } else if (customerGossan.getTipoIdentificador().getId() == TipoDocumentoFiscal.PAS.getValue()) {
            customersCreateRequest.setIdentificationType(DocumentTypeEnum.PASAPORTE.name());
        } else if (customerGossan.getTipoIdentificador().getId() == TipoDocumentoFiscal.NIE.getValue()) {
            customersCreateRequest.setIdentificationType(DocumentTypeEnum.NIE.name());
        } else {
            customersCreateRequest.setIdentificationType(DocumentTypeEnum.NIF.name());
        }
    }
}
