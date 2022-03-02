package es.gossan.mq.it.thirdparties.ptv.ftth.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.it.telecom.ptv.ftth.client.model.RequestCreateSubscription;

public enum ConfigDataAccount {
    from;

    public RequestCreateSubscription customer(AbonadosCCDTO abonado) {
        RequestCreateSubscription requestCreateSubscription = new RequestCreateSubscription();

        setFiscalData(abonado.getCliente(), requestCreateSubscription);

        setContactData(abonado.getCliente(), requestCreateSubscription);

        setBillingAddress(abonado, requestCreateSubscription);

        return requestCreateSubscription;
    }

    private void setBillingAddress(AbonadosCCDTO abonado, RequestCreateSubscription requestCreateSubscription) {
        requestCreateSubscription.setProvincia(abonado.getDireccion().getLocalidad().getProvinciaGEDTO().getName() != null
                ? abonado.getDireccion().getLocalidad().getProvinciaGEDTO().getName()
                : "");

        requestCreateSubscription.setPoblacion(
                !StringUtils.isBlank(abonado.getDireccion().getLocalidad().getName()) ? abonado.getDireccion().getLocalidad().getName() : "");

        requestCreateSubscription.setTipoVia(
                !StringUtils.isBlank(abonado.getDireccion().getTipoCalle().getName()) ? abonado.getDireccion().getTipoCalle().getName() : "");

        requestCreateSubscription
                .setNombreVia(!StringUtils.isBlank(abonado.getDireccion().getTxtCalle()) ? abonado.getDireccion().getTxtCalle() : "");

        requestCreateSubscription
                .setNumeroVia(!StringUtils.isBlank(abonado.getDireccion().getTxtNumero()) ? abonado.getDireccion().getTxtNumero() : "");

        requestCreateSubscription
                .setCodigoPostal(!StringUtils.isBlank(abonado.getDireccion().getCodPostal()) ? abonado.getDireccion().getCodPostal() : "");

        requestCreateSubscription.setPlanta(!StringUtils.isBlank(abonado.getDireccion().getTxtPlanta()) ? abonado.getDireccion().getTxtPlanta() : "");

        requestCreateSubscription.setPuerta(!StringUtils.isBlank(abonado.getDireccion().getTxtPuerta()) ? abonado.getDireccion().getTxtPuerta() : "");

        requestCreateSubscription
                .setEscalera(!StringUtils.isBlank(abonado.getDireccion().getTxtEscalera()) ? abonado.getDireccion().getTxtEscalera() : "");

        requestCreateSubscription
                .setEdificio(!StringUtils.isBlank(abonado.getDireccion().getTxtBloque()) ? abonado.getDireccion().getTxtBloque() : "");
    }

    private void setContactData(ClienteCCDTO customerGossan, RequestCreateSubscription requestCreateSubscription) {
        requestCreateSubscription.setEmail(!StringUtils.isBlank(customerGossan.getTxtEmail()) ? customerGossan.getTxtEmail() : "");
        if (!StringUtils.isBlank(customerGossan.getTxtNumtelf1())) {
            requestCreateSubscription.setNumeroTelefono(customerGossan.getTxtNumtelf1());
        } else if (!StringUtils.isBlank(customerGossan.getTxtNumtelf2())) {
            requestCreateSubscription.setNumeroTelefono(customerGossan.getTxtNumtelf2());
        } else {
            requestCreateSubscription.setNumeroTelefono("");
        }

    }

    private void setFiscalData(ClienteCCDTO customerGossan, RequestCreateSubscription requestCreateSubscription) {
        requestCreateSubscription.setNombre(!StringUtils.isBlank(customerGossan.getTxtNombre()) ? customerGossan.getTxtNombre() : "");
        requestCreateSubscription.setApellido1(!StringUtils.isBlank(customerGossan.getTxtApellido()) ? customerGossan.getTxtApellido() : ".");
        requestCreateSubscription.setApellido2(!StringUtils.isBlank(customerGossan.getTxtLastApellido()) ? customerGossan.getTxtLastApellido() : ".");
        requestCreateSubscription.setDocumento(!StringUtils.isBlank(customerGossan.getTxtIndfiscal()) ? customerGossan.getTxtIndfiscal() : "");

        if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            requestCreateSubscription.setTipoDocumento("CIF");
        } else if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.NIF.getValue()
                || customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.DNI.getValue()) {
            requestCreateSubscription.setTipoDocumento("NIF");
        } else {
            requestCreateSubscription.setTipoDocumento(".");
        }
    }
}
