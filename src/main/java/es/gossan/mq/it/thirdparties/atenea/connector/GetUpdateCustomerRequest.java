package es.gossan.mq.it.thirdparties.atenea.connector;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.it.atenea.model.customer.AteneaDocumentType;
import es.gossan.it.atenea.model.customer.CustomerType;
import es.gossan.it.atenea.model.customer.NewOwner;
import es.gossan.it.atenea.model.customer.UpdateCustomer;

public enum GetUpdateCustomerRequest {
    from;

    public UpdateCustomer customer(ClienteCCDTO dto) {
        UpdateCustomer updateCustomer = new UpdateCustomer();

        NewOwner owner = new NewOwner();
        owner.setCustomerId(String.valueOf(dto.getId()));

        owner.setDocument(dto.getTxtIndfiscal());
        owner.setDocumentType(getFiscalType(dto));

        if (owner.getDocumentType().equals(AteneaDocumentType.CIF.value())) {
            owner.setSocialReason(dto.getTxtNombre());
            owner.setType(CustomerType.EMPRESA.value());
        } else {
            owner.setName(dto.getTxtNombre());
            owner.setFirstName(dto.getTxtApellido());
            owner.setLastName(dto.getTxtLastApellido());
            owner.setType(CustomerType.PARTICULAR.value());
        }

        owner.setNacionalidad(dto.getNacionalidad().getName());

        updateCustomer.setNewOwner(owner);

        return updateCustomer;
    }

    private int getFiscalType(ClienteCCDTO dto) {
        if (dto.getTipoIdentificador().getId().equals(TipoIdentificacionEnum.CIF.getValue())) {
            return AteneaDocumentType.CIF.value();
        } else if (dto.getTipoIdentificador().getId().equals(TipoIdentificacionEnum.PASAPORTE.getValue())) {
            return AteneaDocumentType.PAS.value();
        } else if (dto.getTipoIdentificador().getId().equals(TipoIdentificacionEnum.NIE.getValue())) {
            return AteneaDocumentType.NIE.value();
        }
        return AteneaDocumentType.NIF.value();
    }

}
