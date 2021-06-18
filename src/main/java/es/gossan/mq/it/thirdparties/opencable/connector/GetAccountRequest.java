package es.gossan.mq.it.thirdparties.opencable.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.it.opencable.client.model.Customer;

public enum GetAccountRequest {
    from;

    public Customer customer(ClienteCCDTO customerGossan) {
        if (customerGossan == null)
            return null;

        Customer account = new Customer();

        setFiscalData(customerGossan, account);

        setContactData(customerGossan, account);

        setBillingAddress(customerGossan, account);

        return account;
    }

    private void setBillingAddress(ClienteCCDTO customerGossan, Customer customerOpencable) {
        for (DireccionClienteCCDTO direccionCliente : customerGossan.getDirecciones()) {
            if (direccionCliente.getDireccion().getTipoDireccion().getId() == TipoDireccionEnum.FACTURACION.getValor()) {

                customerOpencable.setAddress(
                        direccionCliente.getDireccion() != null && !StringUtils.isBlank(direccionCliente.getDireccion().getTxtFormatoCalle())
                                ? direccionCliente.getDireccion().getTxtCalle()
                                : "");

                customerOpencable.setLocality(direccionCliente.getDireccion() != null && direccionCliente.getDireccion().getLocalidad() != null
                        && !StringUtils.isBlank(direccionCliente.getDireccion().getLocalidad().getName())
                                ? direccionCliente.getDireccion().getLocalidad().getName()
                                : "");

                customerOpencable
                        .setPostalCode(direccionCliente.getDireccion() != null && !StringUtils.isBlank(direccionCliente.getDireccion().getCodPostal())
                                ? direccionCliente.getDireccion().getCodPostal()
                                : "");

                customerOpencable.setProvince(direccionCliente.getDireccion() != null && direccionCliente.getDireccion().getLocalidad() != null
                        && direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO() != null
                        && !StringUtils.isBlank(direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getName())
                                ? direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getId().toString()
                                : "");

                break;
            }
        }

    }

    private void setContactData(ClienteCCDTO customerGossan, Customer customerOpencable) {
        customerOpencable.setEmail(!StringUtils.isBlank(customerGossan.getTxtEmail()) ? customerGossan.getTxtEmail() : "");

        if (!StringUtils.isBlank(customerGossan.getTxtNumtelf1()))
            customerOpencable.setPhone(customerGossan.getTxtNumtelf1());
        else if (!StringUtils.isBlank(customerGossan.getTxtNumtelf2()))
            customerOpencable.setPhone(customerGossan.getTxtNumtelf2());
        else
            customerOpencable.setPhone("");
    }

    private void setFiscalData(ClienteCCDTO customerGossan, Customer customerOpencable) {
        customerOpencable.setName(!StringUtils.isBlank(customerGossan.getTxtNombre()) ? customerGossan.getTxtNombre() : "");
        customerOpencable.setSurename1(!StringUtils.isBlank(customerGossan.getTxtApellido()) ? customerGossan.getTxtApellido() : "");
        customerOpencable.setSurename2(!StringUtils.isBlank(customerGossan.getTxtLastApellido()) ? customerGossan.getTxtLastApellido() : "");
        customerOpencable.setNifcif(!StringUtils.isBlank(customerGossan.getTxtIndfiscal()) ? customerGossan.getTxtIndfiscal() : "");
    }
}
