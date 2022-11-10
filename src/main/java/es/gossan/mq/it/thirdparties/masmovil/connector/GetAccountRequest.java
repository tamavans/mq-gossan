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

    private static final String TIPO_VIA_DEFECTO = "Calle";
    private static final String[] TIPO_VIA = { "AD", "AP", "Acces", "Acceso", "Acequia", "Acera", "Agregado", "Alameda", "Aldea", "Alqueria de",
            "Alto", "Andador", "Angosta", "Apartamentos", "Apartaments", "Apto", "Arboleda", "Arrabal", "Arroyo", "Assegador", "Atajo", "Atzucat",
            "Autopista", "Autovia", "Auzao", "Auzoa", "Avenida", "Avinguda", "Baixada", "Bajada", "Barr", "Barr.", "Barranco", "Barranquillo",
            "Barreduela", "Barri", "Barriada", "Barrio", "Bda", "Bda Nueva", "Belena", "Bide", "Bloc", "Bloque", "Bulevar", "Calexon",
            TIPO_VIA_DEFECTO, "Calleja", "Callejuela", "Callejón", "Callizo", "Calzada", "Calzadilla", "Camin", "Caminal", "Caminillo", "Camino",
            "Camiño", "Campa", "Campo", "Camps", "Camí", "Canal", "Canella", "Cantillo", "Cantiño", "Cantò", "Cantón", "Carreira", "Carreiro",
            "Carrer", "Carrera", "Carrerada", "Carrero", "Carreron de la", "Carreta de", "Carretera", "Carreterilla", "Carreterin", "Carretil de la",
            "Carretil de las", "Carretil del", "Carril", "Cart", "Casa", "Casería", "Caserío", "Castillo", "Cañada", "Caño", "Centro Comercial",
            "Centro de Ocio", "Cerrillo", "Cerrillos", "Cerro", "Chalet", "Cinturón", "Circumbalacion", "Circumval.lacio", "Circunvalacion",
            "Cjto Rcial", "Cobertizo", "Colegio, Cigarral", "Colonia", "Complejo", "Comunidad de Apartamentos", "Concejo, Colegio", "Conjunto",
            "Corral", "Corrales", "Corralillo", "Corralo", "Corralon", "Corredera", "Corredoira", "Corredor", "Corredorcillo", "Corrillo", "Corriol",
            "Cortijada", "Cortijo", "Cortijos", "Costa", "Costanilla", "Cra", "Crta los", "Cruce", "Cuarta Transv", "Cuarta Transversal",
            "Cuarta Transversal Barrio", "Cuarta Transversal Camino", "Cuarta Transversal Carret", "Cuatroscientos Diez Ctra", "Cuesta",
            "Decima Transversal", "Dehesa", "Despoblado", "Desviacion Carretera", "Desvio Autopista", "Desvio Carretera", "Detrás", "Diputación",
            "Diseminado", "Doce Transversal", "Drecera", "Edificio", "Eirado", "El Callejon del", "El Pontico", "El Rincon", "Embalse",
            "Enlace Carretera de", "Enparantza", "Entrada", "Escala", "Escalera", "Escalerilla de la", "Escalerillas la", "Escalinata", "Espalda",
            "Estación Radio Base", "Estrada", "Etorbidea", "Explanada", "Extramuros", "Extrarradio", "Falda", "Faldas de", "Ferrocarril", "Finca",
            "GP", "Galeria", "General Carretera", "Glorieta", "Gran Avenida de", "Gran Via", "Grup", "Grupo", "Gta", "Hacienda", "Hiribidea", "Hoya",
            "Hoyo", "Huerta, Huerto", "Ibilbidea", "Isla", "Jardin", "Jardins", "Kalea", "Karrika", "La Carrera", "Ladera", "Lago", "Lloc", "Loma",
            "Lomas del", "Lomo", "Los Altos", "Lugar", "Lugares", "Malecon", "Manzana", "Masia", "Mazo", "Meneza Urbanizacion", "Mercado", "Mirador",
            "Moll", "Montaña", "Monte", "Muelle", "Municipio", "Muro", "Novena Transversal", "Novena Travesia", "Nucleo", "Nueva Avenida",
            "Nueva Carretera de", "Nueva Plaza", "Nueva Travesia", "Nueva Urbanizacion", "Nuevo Acceso", "Nuevo Barrio de", "Nuevo Campamento",
            "Octava Trans Camino", "Octava Transversal", "Once Transversal", "POLIGONO", "Pa", "Pago", "Pagos", "Paraje", "Parajelo",
            "Paralela Avenida", "Paralela Camino", "Paramo de", "Paratge", "Parc", "Parc Escola", "Parcela", "Parque", "Particular", "Partida",
            "Partido", "Pas", "Pasada del", "Pasadizo", "Pasaje", "Pasajea", "Pasalekua", "Pasarela", "Pasaxe", "Pasealekua", "Paseo", "Pasillo",
            "Paso", "Pass", "Passadis", "Passatge", "Passe", "Passeig", "Patida", "Pda", "Pedania", "Pg", "Pinar", "Pista", "Pje", "Pl de los", "Pla",
            "Plaa de", "Placa", "Placeta", "Placetuela del", "Placica", "Placita", "Platja", "Playa", "Playetes", "Plaza", "Plazoleta",
            "Plazolilla de", "Plazuela", "Plaça", "Plaçeta", "Poblado", "Polígon", "Polígono", "Polígono Industrial", "Ponte", "Port", "Portal",
            "Portillo", "Praciña", "Prado Travesia", "Praia", "Praz Do", "Praza", "Prazuela", "Prim Transversal Camino", "Primer Barrio",
            "Primer Callejon", "Primer Grupo", "Primera Accesoria", "Primera Avenida", "Primera Bajada", "Primera Bajada de", "Primera Calle",
            "Primera Calleja de", "Primera Cuesta", "Primera Entrada", "Primera Paralela Camino", "Primera Ronda", "Primera Subida",
            "Primera Trans Camino", "Primera Transv", "Primera Transv Camino", "Primera Transv Carretera", "Primera Transversal",
            "Primera Transversal Aveni", "Primera Transversal Barra", "Primera Transversal Barri", "Primera Transversal Camin",
            "Primera Transversal Carri", "Primera Transversal Derec", "Primera Trasera", "Primera Trav Izquierda", "Primera Travesera",
            "Primera Travesia Barrio", "Primera Travesia Camino", "Primera Travesia Ctra de", "Primera Travesia Derecha", "Primera Travesia Izda",
            "Primera Travesia Izqda", "Primera Travesia Izquierd", "Primera Travesia Mgen Izd", "Primera Travesia del", "Primera Travesia do",
            "Primera Travesiade", "Primera Travesía de", "Primera Trnsversal Avda", "Primera Trv", "Primero Callejon", "Primero Travesia",
            "Prj Puente de la", "Prm Transversal Camino", "Prol Avd", "Prol Ctra", "Prol.longaciò", "Prolongación", "Psasatge", "Psg", "Ptda", "Ptge",
            "Puente", "Puerto", "Pujada", "Quinta", "Quinta Avenida", "Quinta Trans Camino", "Quinta Transv", "Quinta Transversal",
            "Quinta Transversal Barrio", "Quinta Transversal Camino", "Quinta Travesia de", "Raco", "Raconada", "Ramal", "Rambla", "Ramblas",
            "Rambleta", "Ramblica Las", "Ramblilla de", "Ramblilla del", "Ramblla de", "Rampa", "Raval", "Replaceta", "Replaceta dels", "Residencial",
            "Ribera", "Riera", "Rincon", "Rinconada", "Rinconcillo", "Rincón de", "Rincón del", "Ronda", "Rondilla", "Rondin de las", "Rotonda",
            "Rua", "Rueiro", "Ruela", "Salida", "Salon", "Sector", "Segunda Accesoria", "Segunda Avenida", "Segunda Bajada", "Segunda Calleja de",
            "Segunda Cañada", "Segunda Cuesta", "Segunda Entrada", "Segunda Paralela Avenida", "Segunda Plaza del", "Segunda Rinconada de la",
            "Segunda Ronda", "Segunda Subida", "Segunda Trans Camino", "Segunda Transv Camino del", "Segunda Transversa", "Segunda Transversal",
            "Segunda Transversal Barri", "Segunda Transversal Camin", "Segunda Travesera", "Segunda Travesia Avenida", "Segunda Travesia Ctra de",
            "Segunda Travesia Derecha", "Segunda Travesia Izqda", "Segunda Travesia Izquierd", "Segunda Travesia Montrove", "Segunda Travesia do",
            "Segunda Travesía", "Segunda Trv", "Segunda Urbanizacion", "Segundo Barrio", "Segundo Callejon", "Segundo Grupo", "Segundo Grupo de",
            "Senda", "Sendero", "Sendilla", "Septima Trans Camino", "Septima Transversal", "Septima Transversal Barri", "Septima Transversal Camin",
            "Serventia", "Sexta Avenida", "Sexta Transversal", "Sexta Transversal Barrio", "Sexta Transversal Camino", "Sgda Transversal Camino",
            "Solar", "Subida", "Terceira Travesia", "Tercer Barrio", "Tercer Callejon", "Tercer Callejon del", "Tercer Grupo", "Tercera Accesoria",
            "Tercera Avenida", "Tercera Calleja de", "Tercera Caññada", "Tercera Entrada", "Tercera Trans Camino", "Tercera Transv",
            "Tercera Transv Camino del", "Tercera Transversal", "Tercera Transversal Aveni", "Tercera Transversal Barri", "Tercera Transversal Camin",
            "Tercera Transversal Carre", "Tercera Trv", "Termino", "Terrenos", "Torrente", "Transito", "Transversal", "Trasera", "Trav",
            "Trav Camino", "Travessera", "Travessìa", "Travesía", "Trva", "Ultima Transversal", "Ultima Travesia", "Undecima Transv Camino",
            "Urb Las", "Urbanitzacio", "Urbanització", "Urbanización", "Valle", "Valls", "Vega de", "Vega del", "Veiga", "Venela", "Vereda", "Veïnat",
            "Viaducto", "Vial", "Viejo Camino", "Viviendas", "Vía", "Xardin", "Zona" };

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

        if (StringUtils.isBlank(direccionFacturacion.getTxtNumero()))
            throw new DataErrorException("Número de dirección no indicado.");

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
        if (streetType != null) {
            for (String value : TIPO_VIA) {
                if (value.equalsIgnoreCase(streetType)) {
                    return value;
                }
            }
        }
        return TIPO_VIA_DEFECTO;
    }
}
