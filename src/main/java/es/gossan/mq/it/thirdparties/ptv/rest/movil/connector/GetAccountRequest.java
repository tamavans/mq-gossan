package es.gossan.mq.it.thirdparties.ptv.rest.movil.connector;

import java.text.SimpleDateFormat;
import java.util.Date;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ClienteSetClienteBody;
import es.gossan.mq.it.data.exception.DataErrorException;

public enum GetAccountRequest {
    from;

    public ClienteSetClienteBody customer(ClienteCCDTO customerGossan) throws DataErrorException {
        ClienteSetClienteBody account = new ClienteSetClienteBody();

        setFiscalData(customerGossan, account);

        setBillingAddress(customerGossan, account);

        setOthers(customerGossan, account);

        return account;
    }

    private void setBillingAddress(ClienteCCDTO customerGossan, ClienteSetClienteBody setUsuarioRequest) {
        if (customerGossan.getDirecciones() == null || customerGossan.getDirecciones().isEmpty()) {
            setUsuarioRequest.setDireccion("-");
            setUsuarioRequest.setPoblacion("-");
            setUsuarioRequest.setCodigopostal("-");
            setUsuarioRequest.setProvincia("-");
        } else {
            for (DireccionClienteCCDTO direccionCliente : customerGossan.getDirecciones()) {
                if (direccionCliente.getDireccion().getTipoDireccion().getId() == TipoDireccionEnum.FACTURACION.getValor()) {

                    setUsuarioRequest.setDireccion(
                            !StringUtils.isBlank(direccionCliente.getDireccion().getTxtCalle()) ? direccionCliente.getDireccion().getTxtCalle()
                                    : "-");

                    setUsuarioRequest.setPoblacion(!StringUtils.isBlank(direccionCliente.getDireccion().getLocalidad().getName())
                            ? direccionCliente.getDireccion().getLocalidad().getName()
                            : "-");

                    setUsuarioRequest.setCodigopostal(
                            !StringUtils.isBlank(direccionCliente.getDireccion().getCodPostal()) ? direccionCliente.getDireccion().getCodPostal()
                                    : "-");

                    setUsuarioRequest.setProvincia(direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getName() != null
                            ? direccionCliente.getDireccion().getLocalidad().getProvinciaGEDTO().getName()
                            : "-");
                    break;
                }
            }
        }
    }

    private void setOthers(ClienteCCDTO customerGossan, ClienteSetClienteBody setUsuarioRequest) {
        if (customerGossan.getFecNacimiento() != null)
            setUsuarioRequest.setFechaNacimiento(new SimpleDateFormat("yyyy/MM/dd").format(customerGossan.getFecNacimiento()));
        else
            setUsuarioRequest.setFechaNacimiento(new SimpleDateFormat("yyyy/MM/dd").format(new Date()));

        setUsuarioRequest.setPais("34");
    }

    private void setFiscalData(ClienteCCDTO customerGossan, ClienteSetClienteBody setUsuarioRequest) throws DataErrorException {
        setUsuarioRequest.setNombre(!StringUtils.isBlank(customerGossan.getTxtNombre()) ? customerGossan.getTxtNombre() : "");
        setUsuarioRequest.setApellido1(!StringUtils.isBlank(customerGossan.getTxtApellido()) ? customerGossan.getTxtApellido() : "-");
        setUsuarioRequest.setApellido2(!StringUtils.isBlank(customerGossan.getTxtLastApellido()) ? customerGossan.getTxtLastApellido() : "-");
        setUsuarioRequest.setNif(!StringUtils.isBlank(customerGossan.getTxtIndfiscal()) ? customerGossan.getTxtIndfiscal() : "");

        if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            setUsuarioRequest.setTipoNif("C");
            setUsuarioRequest.setTipocliente("S");
        } else if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.NIF.getValue()
                || customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.DNI.getValue()
                || customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.DNI_SIN_VALIDAR.getValue()) {
            setUsuarioRequest.setTipoNif("N");
            setUsuarioRequest.setTipocliente("R");
        } else if (customerGossan.getTipoIdentificador().getId() == TipoIdentificacionEnum.PASAPORTE.getValue()) {
            setUsuarioRequest.setTipoNif("P");
            setUsuarioRequest.setTipocliente("R");
        } else {
            throw new DataErrorException("Tipo identificador fiscal " + customerGossan.getTipoIdentificador().getId() + " no válido");
        }
    }
}
