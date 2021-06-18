package es.gossan.mq.test.utils;

import java.util.UUID;

import es.gossan.common.dto.app.ge.direccion.DireccionCCDTO;
import es.gossan.common.dto.app.ge.direccion.LocalidadGEDTO;
import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
import es.gossan.common.dto.app.ge.direccion.ProvinciaGEDTO;
import es.gossan.common.dto.app.ge.direccion.TipoCalleCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.common.utils.Constantes;

public enum DireccionesTestHelper {

    build;

    public static final long ID_TIPO_CALLE = 1l;
    public static final long ID_LOC = 1l;
    public static final long ID_PROV = 1l;
    public static final long ID_PAIS = Constantes.Direcciones.PAIS_ESP;

    public DireccionCCDTO createValidAddress(TipoDireccionEnum tipoDireccion) {
        DireccionCCDTO direccion = new DireccionCCDTO();
        direccion.setCodPostal("11111");

        direccion.setTipoDireccion(new TipoDireccionCCDTO(tipoDireccion.getValor()));

        direccion.setLocalidad(new LocalidadGEDTO(ID_LOC));
        direccion.getLocalidad().setName(UUID.randomUUID().toString().substring(0, 30));

        direccion.getLocalidad().setPaisGEDTO(new PaisGEDTO(ID_PAIS));
        direccion.getLocalidad().getPaisGEDTO().setName(UUID.randomUUID().toString().substring(0, 30));

        direccion.getLocalidad().setProvinciaGEDTO(new ProvinciaGEDTO(ID_PROV));
        direccion.getLocalidad().getProvinciaGEDTO().setName(UUID.randomUUID().toString().substring(0, 30));
        direccion.getLocalidad().getProvinciaGEDTO().setPaisGEDTO(direccion.getLocalidad().getPaisGEDTO());

        direccion.setTipoCalle(new TipoCalleCCDTO(ID_TIPO_CALLE));
        direccion.setTxtCalle(UUID.randomUUID().toString().substring(0, 30));
        direccion.setTxtNumero("1");

        return direccion;
    }
}
