package es.gossan.mq.it.thirdparties.masmovil.connector;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.ComunidadAutonoma;
import es.gossan.common.dto.app.ge.direccion.DireccionCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.it.masmovil.client.model.AccountRequest;
import es.gossan.mq.it.data.exception.DataErrorException;

public enum GetAccountRequest {
    from;

    public AccountRequest customer(ClienteCCDTO customer) throws DataErrorException {
        if (customer == null)
            return null;

        AccountRequest account = new AccountRequest();

        setFiscalData(customer, account);

        setContactData(customer, account);

        setAddressData(customer, account);

        return account;
    }

    private void setAddressData(ClienteCCDTO customer, AccountRequest account) throws DataErrorException {
        DireccionCCDTO direccionFacturacion = null;
        for (DireccionClienteCCDTO customerAddress : customer.getDirecciones())
            if (customerAddress.getDireccion().getTipoDireccion().getId() == TipoDireccionEnum.FACTURACION.getValor()) {
                direccionFacturacion = customerAddress.getDireccion();
                break;
            }

        if (direccionFacturacion == null)
            throw new DataErrorException("Dirección de facturación del cliente no encontrada");

        if (direccionFacturacion.getLocalidad() == null)
            throw new DataErrorException("Localidad no presente en la dirección de facturación con id " + direccionFacturacion.getId());

        Optional<ComunidadAutonoma> optionalComunidadAutonoma = ComunidadAutonoma
                .ofProvincia(direccionFacturacion.getLocalidad().getProvinciaGEDTO().getId().intValue());

        if (!optionalComunidadAutonoma.isPresent())
            throw new DataErrorException(
                    "Comunidad autonónica no encontrada para provincia con id " + direccionFacturacion.getLocalidad().getProvinciaGEDTO().getId());

        account.setRegion(String.valueOf(optionalComunidadAutonoma.get().getId()));
        account.setProvince(StringUtils.leftPad(String.valueOf(direccionFacturacion.getLocalidad().getProvinciaGEDTO().getId()), 2, '0'));
        account.setTown(direccionFacturacion.getLocalidad().getName());
        account.setPostalCode(direccionFacturacion.getCodPostal());

        account.setRoadName(direccionFacturacion.getTxtCalle());
        account.setRoadType(getRoadType(direccionFacturacion.getTipoCalle().getName()));
        account.setRoadNumber(direccionFacturacion.getTxtNumero());

        account.setBuildingPortal(direccionFacturacion.getTxtBloque());
        account.setStair(direccionFacturacion.getTxtEscalera());
        account.setFlat(direccionFacturacion.getTxtPlanta());
        account.setDoor(direccionFacturacion.getTxtPuerta());
    }

    private void setContactData(ClienteCCDTO customer, AccountRequest account) {
        account.setEmail(customer.getTxtEmail());
        if (!StringUtils.isBlank(customer.getTxtNumtelf1()))
            account.setPhone(customer.getTxtNumtelf1());
        else if (!StringUtils.isBlank(customer.getTxtNumtelf2()))
            account.setPhone(customer.getTxtNumtelf2());
    }

    private void setFiscalData(ClienteCCDTO customer, AccountRequest account) {
        if (customer.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            account.setCorporateName(customer.getName());
            account.setDocumentNumber(customer.getTxtIndfiscal());
            account.setDocumentType(AccountRequest.DocumentTypeEnum.CIF);
            // Aunque en la documentación indica que Name y Surname no son necesario el API los solicita
            account.setName("-");
            account.setSurname("-");
        } else {
            account.setName(customer.getTxtNombre());

            StringBuilder surname = new StringBuilder();
            if (!StringUtils.isBlank(customer.getTxtApellido()))
                surname.append(customer.getTxtApellido());

            if (!StringUtils.isBlank(customer.getTxtLastApellido())) {
                if (StringUtils.isBlank(customer.getTxtApellido())) {
                    surname.append(customer.getTxtApellido());
                } else {
                    surname.append(" ").append(customer.getTxtLastApellido());
                }
            }
            account.setSurname(surname.toString());
            account.setDocumentNumber(customer.getTxtIndfiscal());

            if (customer.getTipoIdentificador().getId() == TipoIdentificacionEnum.PASAPORTE.getValue()) {
                account.setDocumentType(AccountRequest.DocumentTypeEnum.PASAPORTE);
                account.setNationality(customer.getNacionalidad().getCodIso());
            } else if (customer.getTipoIdentificador().getId() == TipoIdentificacionEnum.NIE.getValue()) {
                account.setDocumentType(AccountRequest.DocumentTypeEnum.NIE);
            } else {
                account.setDocumentType(AccountRequest.DocumentTypeEnum.NIF);
            }
        }
    }

    private String getRoadType(String streetType) {
        if ("C/".equalsIgnoreCase(streetType)) {
            return "CALLE";
        }
        return streetType;
    }
}
