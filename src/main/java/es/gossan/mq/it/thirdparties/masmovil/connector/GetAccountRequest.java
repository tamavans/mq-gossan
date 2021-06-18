package es.gossan.mq.it.thirdparties.masmovil.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.ComunidadAutonoma;
import es.gossan.common.dto.app.ge.direccion.DireccionCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.it.masmovil.client.model.AccountDocumentType;
import es.gossan.it.masmovil.client.model.AccountRequest;

public enum GetAccountRequest {
    from;

    public AccountRequest customer(ClienteCCDTO customer) {
        if (customer == null)
            return null;

        AccountRequest account = new AccountRequest();

        setFiscalData(customer, account);

        setContactData(customer, account);

        setAddressData(customer, account);

        return account;
    }

    private void setAddressData(ClienteCCDTO customer, AccountRequest account) {
        DireccionCCDTO address = null;
        for (DireccionClienteCCDTO customerAddress : customer.getDirecciones())
            if (customerAddress.getDireccion().getTipoDireccion().getId() == TipoDireccionEnum.FACTURACION.getValor()) {
                address = customerAddress.getDireccion();
                break;
            }
        account.setRegion(String.valueOf(ComunidadAutonoma.ofProvincia(address.getLocalidad().getProvinciaGEDTO().getId().intValue()).get().getId()));
        account.setProvince(String.valueOf(address.getLocalidad().getProvinciaGEDTO().getId()));
        account.setTown(address.getLocalidad().getName());
        account.setPostalCode(address.getCodPostal());

        account.setRoadName(address.getTxtCalle());
        account.setRoadType(getRoadType(address.getTipoCalle().getName()));
        account.setRoadNumber(address.getTxtNumero());

        account.setBuildingPortal(address.getTxtBloque());
        account.setStair(address.getTxtEscalera());
        account.setFlat(address.getTxtPlanta());
        account.setDoor(address.getTxtPuerta());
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
            account.setDocumentType(AccountDocumentType.CIF.value());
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
                account.setDocumentType(AccountDocumentType.PASAPORTE.value());
                account.setNationality(customer.getNacionalidad().getCodIso());
            }
            if (customer.getTipoIdentificador().getId() == TipoIdentificacionEnum.NIE.getValue()) {
                account.setDocumentType(AccountDocumentType.NIE.value());
            } else {
                account.setDocumentType(AccountDocumentType.NIF.value());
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
