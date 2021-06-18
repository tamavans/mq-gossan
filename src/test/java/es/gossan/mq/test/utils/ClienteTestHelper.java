package es.gossan.mq.test.utils;

import java.util.ArrayList;

import es.gossan.common.dto.app.bi.facturacion.CatImpositivaBIDTO;
import es.gossan.common.dto.app.bi.facturacion.CiclosBIDTO;
import es.gossan.common.dto.app.cc.clientes.CATClienteDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.GRPImpresionDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
import es.gossan.common.dto.app.co.cobros.FormaPagoCODTO;
import es.gossan.common.dto.app.ge.TipoImpresionGEDTO;
import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.common.utils.Constantes;

public enum ClienteTestHelper {
    build;

    public ClienteCCDTO createValid() {
        ClienteCCDTO dto = new ClienteCCDTO();
        dto.setTxtNombre("Test");
        dto.setTxtApellido("Apellido1");
        dto.setTxtApellido("Apellido2");
        dto.setTxtIndfiscal("D81423691");

        dto.setNacionalidad(new PaisGEDTO(Constantes.Direcciones.PAIS_ESP));
        dto.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.CIF.getValue(), null));

        dto.setCatCliente(new CATClienteDTO(1l));
        dto.setCatImpositiva(new CatImpositivaBIDTO(1l));
        dto.setTipoImpresion(new TipoImpresionGEDTO(1l));
        dto.setGrpImpresion(new GRPImpresionDTO(1l));
        dto.setCiclo(new CiclosBIDTO(1l));
        dto.setTxtEmail("jmsanchez@gossan.es");

        dto.setDirecciones(new ArrayList<>(2));
        dto.getDirecciones().add(new DireccionClienteCCDTO(dto, DireccionesTestHelper.build.createValidAddress(TipoDireccionEnum.FACTURACION)));
        dto.getDirecciones().add(new DireccionClienteCCDTO(dto, DireccionesTestHelper.build.createValidAddress(TipoDireccionEnum.INSTALACION)));

        dto.setFormapago(new FormaPagoCODTO(1l));
        dto.setTxtNumformatopago("92515801412115359082");
        dto.setNumDiasvenc("1");
        return dto;
    }
}
