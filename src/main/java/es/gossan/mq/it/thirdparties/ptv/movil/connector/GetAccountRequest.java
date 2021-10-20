package es.gossan.mq.it.thirdparties.ptv.movil.connector;

import java.text.SimpleDateFormat;
import java.util.Date;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.it.telecom.ptv.model.SetUsuarioRequest;

public enum GetAccountRequest {
    from;

    public SetUsuarioRequest customer(ClienteCCDTO customerGossan) {
        SetUsuarioRequest account = new SetUsuarioRequest();

        setFiscalData(customerGossan, account);

        setContactData(customerGossan, account);

        setBillingAddress(customerGossan, account);

        setOthers(account);

        return account;
    }

    private void setBillingAddress(ClienteCCDTO customerGossan, SetUsuarioRequest setUsuarioRequest) {
        if (customerGossan.getDirecciones() != null) {
            for (DireccionClienteCCDTO direccionCliente : customerGossan.getDirecciones()) {
                if (direccionCliente.getDireccion().getTipoDireccion().getId() == TipoDireccionEnum.FACTURACION.getValor()) {

                    setUsuarioRequest.setDireccion(
                            !StringUtils.isBlank(direccionCliente.getDireccion().getTxtCalle()) ? direccionCliente.getDireccion().getTxtCalle() : "");

                    setUsuarioRequest.setPoblacion(!StringUtils.isBlank(direccionCliente.getDireccion().getLocalidad().getName())
                            ? direccionCliente.getDireccion().getLocalidad().getName()
                            : "");

                    setUsuarioRequest.setCp(
                            !StringUtils.isBlank(direccionCliente.getDireccion().getCodPostal()) ? direccionCliente.getDireccion().getCodPostal()
                                    : "");

                    setUsuarioRequest.setProvinica(direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getName() != null
                            ? direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getName()
                            : "");
                    break;
                }
            }
        }
    }

    private void setOthers(SetUsuarioRequest setUsuarioRequest) {
        setUsuarioRequest.setFechanac(new SimpleDateFormat("yyyyMMdd").format(new Date()));
    }

    private void setContactData(ClienteCCDTO customerGossan, SetUsuarioRequest setUsuarioRequest) {
        setUsuarioRequest.setEmail(!StringUtils.isBlank(customerGossan.getTxtEmail()) ? customerGossan.getTxtEmail() : "");
    }

    private void setFiscalData(ClienteCCDTO customerGossan, SetUsuarioRequest setUsuarioRequest) {
        setUsuarioRequest.setNombre(!StringUtils.isBlank(customerGossan.getTxtNombre()) ? customerGossan.getTxtNombre() : "");
        setUsuarioRequest.setApellido1(!StringUtils.isBlank(customerGossan.getTxtApellido()) ? customerGossan.getTxtApellido() : "");
        setUsuarioRequest.setApellido2(!StringUtils.isBlank(customerGossan.getTxtLastApellido()) ? customerGossan.getTxtLastApellido() : "");
        setUsuarioRequest.setNif(!StringUtils.isBlank(customerGossan.getTxtIndfiscal()) ? customerGossan.getTxtIndfiscal() : "");

        if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            setUsuarioRequest.setTiponif("C");
            setUsuarioRequest.setTipoCliente("S");
        } else if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.NIF.getValue()
                || customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.DNI.getValue()) {
            setUsuarioRequest.setTiponif("N");
            setUsuarioRequest.setTipoCliente("R");
        } else {
            setUsuarioRequest.setTiponif("P");
            setUsuarioRequest.setTipoCliente("R");
        }
    }
}
