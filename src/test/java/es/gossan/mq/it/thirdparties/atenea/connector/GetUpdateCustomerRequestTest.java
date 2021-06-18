package es.gossan.mq.it.thirdparties.atenea.connector;

import java.util.UUID;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
import es.gossan.it.atenea.model.customer.AteneaDocumentType;
import es.gossan.it.atenea.model.customer.CustomerType;
import es.gossan.it.atenea.model.customer.UpdateCustomer;

public class GetUpdateCustomerRequestTest {

    private GetUpdateCustomerRequest map = GetUpdateCustomerRequest.from;

    @Test
    public void shouldGetUpdateCustomerNIFFromGossanCustomer() {
        // given
        ClienteCCDTO customer = createCustomer(1l);

        // when
        UpdateCustomer updateCustomer = map.customer(customer);

        // then
        Assertions.assertThat(updateCustomer.getNewOwner().getCustomerId()).isEqualTo(customer.getId());

        Assertions.assertThat(updateCustomer.getNewOwner().getType()).isEqualTo(CustomerType.PARTICULAR.value());

        Assertions.assertThat(updateCustomer.getNewOwner().getDocumentType()).isEqualTo(AteneaDocumentType.NIF.value());
        Assertions.assertThat(updateCustomer.getNewOwner().getDocument()).isEqualTo(customer.getTxtIndfiscal());

        Assertions.assertThat(updateCustomer.getNewOwner().getName()).isEqualTo(customer.getTxtNombre());
        Assertions.assertThat(updateCustomer.getNewOwner().getFisrtName()).isEqualTo(customer.getTxtApellido());
        Assertions.assertThat(updateCustomer.getNewOwner().getLastName()).isEqualTo(customer.getTxtLastApellido());

        Assertions.assertThat(updateCustomer.getNewOwner().getNacionalidad()).isEqualTo(customer.getNacionalidad().getName());
    }

    private ClienteCCDTO createCustomer(long customerId) {
        ClienteCCDTO customer = new ClienteCCDTO(customerId);
        customer.setCodSec(2l);
        customer.setTxtNombre(UUID.randomUUID().toString());
        customer.setTxtApellido(UUID.randomUUID().toString());
        customer.setTxtLastApellido(UUID.randomUUID().toString());
        customer.setTxtIndfiscal(UUID.randomUUID().toString());
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), null));

        customer.setNacionalidad(new PaisGEDTO(1l));

        return customer;
    }

}
