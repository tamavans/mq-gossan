package es.gossan.mq.itx.personalize.parlem.paymefy.listeners;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public class ListenerPaymefyParlemCommon {

    private ListenerPaymefyParlemCommon() {

    }

    private static final String ALIAS_SONNET = "Sonnet";
    private static final String ALIAS_TECNOSO = "Tecnoso";
    private static final String ALIAS_LEMON = "Lemon";
    private static final String ALIAS_PARLEM = "Parlem";
    private static final String ALIAS_APROOP = "Aproop";
    private static final String ALIAS_WICAT = "Wicat";
    private static final String ALIAS_XARTIC = "Xartic";
    private static final String ALIAS_ENERGIA = "Energia";

    private static final int SERIE_RESIDENCIAL_ID = 1;
    private static final int SERIE_EMPRESA_PARLEM_ID = 2;
    private static final int SERIE_EMPRESA_LEMON_ID = 3;
    private static final int SERIE_TECNOSO_ID = 4;
    private static final int SERIE_SONNET_ID = 5;
    private static final int SERIE_APROOP_ID = 6;
    private static final int SERIE_WICAT_ID = 7;
    private static final int SERIE_XARTIC_ID = 8;
    private static final int SERIE_ENERGIA_ID = 9;

    public static String collectorAlias(FacturaBIDTO factura) throws DataErrorException {
        if (factura.getNumSerieBIDTO() == null) {
            throw new DataErrorException("Factura sin serie establecida");
        }

        if (factura.getNumSerieBIDTO().getId() == SERIE_RESIDENCIAL_ID || factura.getNumSerieBIDTO().getId() == SERIE_EMPRESA_PARLEM_ID) {
            return ALIAS_PARLEM;
        } else if (factura.getNumSerieBIDTO().getId() == SERIE_EMPRESA_LEMON_ID) {
            return ALIAS_LEMON;
        } else if (factura.getNumSerieBIDTO().getId() == SERIE_TECNOSO_ID) {
            return ALIAS_TECNOSO;
        } else if (factura.getNumSerieBIDTO().getId() == SERIE_SONNET_ID) {
            return ALIAS_SONNET;
        } else if (factura.getNumSerieBIDTO().getId() == SERIE_APROOP_ID) {
            return ALIAS_APROOP;
        } else if (factura.getNumSerieBIDTO().getId() == SERIE_WICAT_ID) {
            return ALIAS_WICAT;
        } else if (factura.getNumSerieBIDTO().getId() == SERIE_XARTIC_ID) {
            return ALIAS_XARTIC;
        } else if (factura.getNumSerieBIDTO().getId() == SERIE_ENERGIA_ID) {
            return ALIAS_ENERGIA;
        } else {
            throw new DataErrorException("Serie no válida");
        }
    }
}
