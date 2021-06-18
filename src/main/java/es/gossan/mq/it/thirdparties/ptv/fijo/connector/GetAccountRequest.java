package es.gossan.mq.it.thirdparties.ptv.fijo.connector;

import java.text.SimpleDateFormat;
import java.util.Date;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestSetUsuario;

public enum GetAccountRequest {
    from;

    public RequestSetUsuario customer(ClienteCCDTO customerGossan) {
        RequestSetUsuario account = new RequestSetUsuario();

        setFiscalData(customerGossan, account);

        setBillingAddress(customerGossan, account);

        setOthers(account);

        return account;
    }

    private void setBillingAddress(ClienteCCDTO customerGossan, RequestSetUsuario requestSetUsuario) {
        for (DireccionClienteCCDTO direccionCliente : customerGossan.getDirecciones()) {
            if (direccionCliente.getDireccion().getTipoDireccion().getId() == TipoDireccionEnum.FACTURACION.getValor()) {

                StringBuilder direccion = new StringBuilder();

                if (!StringUtils.isBlank(direccionCliente.getDireccion().getTxtCalle()))
                    direccion.append(direccionCliente.getDireccion().getTxtCalle());

                if (!StringUtils.isBlank(direccionCliente.getDireccion().getLocalidad().getName())) {
                    direccion.append(", ");
                    direccion.append(direccionCliente.getDireccion().getLocalidad().getName());
                }

                if (!StringUtils.isBlank(direccionCliente.getDireccion().getCodPostal())) {

                    direccion.append(" (");
                    direccion.append(direccionCliente.getDireccion().getCodPostal());
                    direccion.append(") ");
                }

                if (!StringUtils.isBlank(direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getName())) {
                    direccion.append(" ");
                    direccion.append(direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getName());
                }

                requestSetUsuario.setDireccion(direccion.toString());

                break;
            }
        }
    }

    private void setOthers(RequestSetUsuario requestSetUsuario) {
        requestSetUsuario.setFechanac(new SimpleDateFormat("yyyyMMdd").format(new Date()));
    }

    private void setFiscalData(ClienteCCDTO customerGossan, RequestSetUsuario requestSetUsuario) {
        requestSetUsuario.setNombre(!StringUtils.isBlank(customerGossan.getTxtNombre()) ? customerGossan.getTxtNombre() : "");

        if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            requestSetUsuario.setApellido1(!StringUtils.isBlank(customerGossan.getTxtApellido()) ? customerGossan.getTxtApellido() : ".");
            requestSetUsuario.setApellido2(!StringUtils.isBlank(customerGossan.getTxtLastApellido()) ? customerGossan.getTxtLastApellido() : ".");
        } else {
            requestSetUsuario.setApellido1(!StringUtils.isBlank(customerGossan.getTxtApellido()) ? customerGossan.getTxtApellido() : "");
            requestSetUsuario.setApellido2(!StringUtils.isBlank(customerGossan.getTxtLastApellido()) ? customerGossan.getTxtLastApellido() : "");
        }

        requestSetUsuario.setNif(!StringUtils.isBlank(customerGossan.getTxtIndfiscal()) ? customerGossan.getTxtIndfiscal() : "");

        if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            requestSetUsuario.setTiponif("C");
            requestSetUsuario.setTipocliente("S");
        } else if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.NIF.getValue()
                || customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.DNI.getValue()) {
            requestSetUsuario.setTiponif("N");
            requestSetUsuario.setTipocliente("R");
        } else {
            requestSetUsuario.setTiponif("P");
            requestSetUsuario.setTipocliente("R");
        }
    }
}
