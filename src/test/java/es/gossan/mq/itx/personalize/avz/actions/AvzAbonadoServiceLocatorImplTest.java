package es.gossan.mq.itx.personalize.avz.actions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;

import es.gossan.common.dto.app.bi.facturacion.CargosBIDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.mk.comercial.PaqueteServicioMKDTO;
import es.gossan.common.dto.app.mk.comercial.PaquetesMKDTO;
import es.gossan.common.dto.app.mk.comercial.ServiciosMKDTO;
import es.gossan.mq.it.data.bi.CargosBIService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.PaqueteServiciosMKService;

@ExtendWith(MockitoExtension.class)
class AvzAbonadoServiceLocatorImplTest {

    @InjectMocks
    private AvzAbonadoServiceLocatorImpl avzAbonadoServiceLocatorImpl;

    @Mock
    private PaqueteServiciosMKService paqueteServiciosMKService;

    @Mock
    private CargosBIService cargosBIService;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void should_listServices_When_selectedPackage() throws DataRuleException, DataErrorException {
        // given
        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setPaquete(new PaquetesMKDTO(1l));
        final PaqueteServicioMKDTO pservicio = new PaqueteServicioMKDTO(new ServiciosMKDTO(1l));
        pservicio.setPaquete(abonado.getPaquete());
        given(paqueteServiciosMKService.find(argThat(p -> p.isVigente() && p.getPaquete().getId().equals(abonado.getPaquete().getId()))))
                .willReturn(Collections.singletonList(pservicio));

        given(cargosBIService.find(any(CargosBIDTO.class))).willReturn(null);

        // when
        List<AbonadoServicioCCDTO> servicios = avzAbonadoServiceLocatorImpl.acquireServices(abonado);

        // then
        assertNotNull(servicios);
        assertFalse(servicios.isEmpty());

        servicios.stream().forEach(abs -> assertTrue(abs.getServicio().getId().equals(pservicio.getServicio().getId())));

    }

    @Test
    public void should_DataErrorException_When_abonadoWithoutPacakge() throws DataRuleException {
        // given
        final AbonadosCCDTO abonado = new AbonadosCCDTO();

        // when
        Assertions.assertThrows(DataErrorException.class, () -> {
            avzAbonadoServiceLocatorImpl.acquireServices(abonado);
        });

        abonado.setPaquete(new PaquetesMKDTO());
        Assertions.assertThrows(DataErrorException.class, () -> {
            avzAbonadoServiceLocatorImpl.acquireServices(abonado);
        });

    }

}
