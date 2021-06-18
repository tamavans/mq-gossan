package es.gossan.mq.it.thirdparties.ptv.zapi.connector;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
import es.gossan.it.zapi.model.CreateCustomer;
import es.gossan.mq.it.data.exception.DataErrorException;

public class GetZapiCustomerTest {

    private GetZapiCustomer getZapiCustomerFrom = GetZapiCustomer.FROM;

    @Test
    public void shouldZapiCustomerWhenGossanCustomer() throws DataErrorException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.setId(1l);
        customer.setTxtNombre("Prueba");
        customer.setTxtApellido("Apellido");
        customer.setTxtLastApellido("Apellido2");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTxtEmail("manuel@gossan.com");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), ""));

        // when
        CreateCustomer zapiCustomer = getZapiCustomerFrom.customer(customer);

        // then
        assertNotNull(zapiCustomer);
        Assertions.assertThat(zapiCustomer.getNombre()).isEqualTo(customer.getTxtNombre());
        Assertions.assertThat(zapiCustomer.getApellido1()).isEqualTo(customer.getTxtApellido());
        Assertions.assertThat(zapiCustomer.getApellido2()).isEqualTo(customer.getTxtLastApellido());
        Assertions.assertThat(zapiCustomer.getDocumento()).isEqualTo(customer.getTxtIndfiscal());
        Assertions.assertThat(zapiCustomer.getTipoDocumento()).isEqualTo("N");
        Assertions.assertThat(zapiCustomer.getFechaNacimiento()).isNull();
        Assertions.assertThat(zapiCustomer.getPais()).isEqualTo("0");
        Assertions.assertThat(zapiCustomer.getTipoRiesgo()).isEqualTo("R");
    }

    @Test
    void shouldGetFirstMailWhenGossanCustomerHasMoreOne() throws DataErrorException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.setId(1l);
        customer.setTxtNombre("Prueba");
        customer.setTxtApellido("Apellido");
        customer.setTxtLastApellido("Apellido2");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTxtEmail("jmsanchez@gossan.es;jmsanchez@gossan.es");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), ""));

        // when
        CreateCustomer zapiCustomer = getZapiCustomerFrom.customer(customer);

        // then
        assertNotNull(zapiCustomer);
        Assertions.assertThat(zapiCustomer.getEmail()).isEqualTo("jmsanchez@gossan.es");
        Assertions.assertThat(zapiCustomer.getDireccion()).isEqualTo(zapiCustomer.getEmail());

    }

    @Test
    public void shouldEmptyDateWhenGossanCustomerDateNull() throws DataErrorException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.setId(1l);
        customer.setTxtEmail("manuel@gossan.com");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), ""));

        // when
        CreateCustomer zapiCustomer = getZapiCustomerFrom.customer(customer);

        // then
        assertNotNull(zapiCustomer);
        Assertions.assertThat(zapiCustomer.getFechaNacimiento()).isNull();
    }

    @Test
    public void shouldDateFormattedWhenGossanCustomerDate() throws DataErrorException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        customer.setTxtEmail("manuel@gossan.com");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), ""));

        customer.setFecNacimiento(Date.from(LocalDate.of(2020, 8, 1).atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));
        final String dateExpected = "20200801";

        // when
        CreateCustomer zapiCustomer = getZapiCustomerFrom.customer(customer);

        // then
        assertNotNull(zapiCustomer);
        Assertions.assertThat(zapiCustomer.getFechaNacimiento()).isEqualTo(dateExpected);
    }

    @Test
    public void shouldTipoExtranjeroWhenGossanCustomerPassport() throws DataErrorException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        customer.setTxtEmail("manuel@gossan.com");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.PASAPORTE.getValue(), ""));
        final String expected = "P";

        // when
        CreateCustomer zapiCustomer = getZapiCustomerFrom.customer(customer);

        // then
        assertNotNull(zapiCustomer);
        Assertions.assertThat(zapiCustomer.getTipoDocumento()).isEqualTo(expected);
    }

    @Test
    public void shouldTipoNacWhenGossanCustomerCIF() throws DataErrorException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        customer.setTxtEmail("manuel@gossan.com");
        customer.setTxtIndfiscal("B86717014");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.CIF.getValue(), ""));
        final String expected = "C";

        // when
        CreateCustomer zapiCustomer = getZapiCustomerFrom.customer(customer);

        // then
        assertNotNull(zapiCustomer);
        Assertions.assertThat(zapiCustomer.getTipoDocumento()).isEqualTo(expected);
    }

    @Test
    public void shouldTipoNacWhenGossanCustomerNIF() throws DataErrorException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        customer.setTxtEmail("manuel@gossan.com");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.NIF.getValue(), ""));
        final String expected = "N";

        // when
        CreateCustomer zapiCustomer = getZapiCustomerFrom.customer(customer);

        // then
        assertNotNull(zapiCustomer);
        Assertions.assertThat(zapiCustomer.getTipoDocumento()).isEqualTo(expected);
    }

    @Test
    public void shouldTipoNacWhenGossanCustomerDNI() throws DataErrorException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        customer.setTxtEmail("manuel@gossan.com");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), ""));
        final String expected = "N";

        // when
        CreateCustomer zapiCustomer = getZapiCustomerFrom.customer(customer);

        // then
        assertNotNull(zapiCustomer);
        Assertions.assertThat(zapiCustomer.getTipoDocumento()).isEqualTo(expected);
    }

    @Test
    public void shouldErrorIndFiscalNoValid() throws DataErrorException {
        Exception exception = assertThrows(DataErrorException.class, () -> {
            // given
            final ClienteCCDTO customer = new ClienteCCDTO(1l);
            customer.setTxtEmail("manuel@gossan.com");
            customer.setTxtIndfiscal("12345678A");

            // when
            getZapiCustomerFrom.customer(customer);
        });

        String expectedMessage = "Identificación fiscal no válida";
        String actualMessage = exception.getMessage();

        assertTrue(actualMessage.contains(expectedMessage));
    }

    @Test
    public void shouldErrorEmailNoValid() throws DataErrorException {
        Exception exception = assertThrows(DataErrorException.class, () -> {
            // given
            final ClienteCCDTO customer = new ClienteCCDTO(1l);
            customer.setTxtEmail("manuel@gossancom");
            customer.setTxtIndfiscal("12345678Z");

            // when
            getZapiCustomerFrom.customer(customer);
        });

        String expectedMessage = "Email no válido";
        String actualMessage = exception.getMessage();

        assertTrue(actualMessage.contains(expectedMessage));
    }
}
