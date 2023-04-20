package es.gossan.mq.it.thirdparties.masmovil.connector;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.it.masmovil.client.model.NewLineRequestLineInfo;
import es.gossan.it.masmovil.client.model.NewLineRequestLineInfo.DocumentTypeEnum;
import es.gossan.mq.it.data.exception.DataErrorException;

public enum GetNewLineRequest {
    from;

    private SimpleDateFormat gossanDateFormat = new SimpleDateFormat(GosFormatter.Date.DATE_FORMAT);
    private SimpleDateFormat masmovilDateFormat = new SimpleDateFormat("yyyy-MM-dd");

    public NewLineRequestLineInfo subscriber(ClienteCCDTO customer, AbonadosCCDTO subscriber) throws DataErrorException {
        NewLineRequestLineInfo newLine = new NewLineRequestLineInfo();
        Map<Long, String> attributes = subscriber.getAttributeMap();
        configureSIM(subscriber, attributes, newLine);

        configureTitular(customer, attributes, newLine);

        return newLine;
    }

    private void configureSIM(AbonadosCCDTO abonado, Map<Long, String> attributes, NewLineRequestLineInfo newLine) throws DataErrorException {
        newLine.setIccid(attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
        newLine.setPhoneNumber(abonado.getTxtTerminal());

        if (esPortabilidadLineaPrepago(attributes)) {
            newLine.setIccidDonante(attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE));
        }

        newLine.setDonorOperator(attributes.get(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE));

        // El día 20/04/2023 José Atonio López García a través de Avanza notificó que, los códigos de operador donante se tendrán que incluir con 3
        // dígitos.
        if (StringUtils.isNoneBlank(newLine.getDonorOperator())) {
            newLine.setDonorOperator(StringUtils.right("000" + attributes.get(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE), 3));
        }

        try {
            String fechaPortabilidad = attributes.get(Constantes.Atributos.Telefonia.MOVIL_FEC_PORTABILIDAD);
            if (!StringUtils.isBlank(fechaPortabilidad)) {

                Calendar calendarPortabilidad = Calendar.getInstance();
                calendarPortabilidad.setTime(gossanDateFormat.parse(fechaPortabilidad));

                Calendar calendar = Calendar.getInstance();
                calendar.add(Calendar.HOUR, 72);

                // Las portabilidades inferiores a 72 horas tienen que ir sin fecha de portabilidad
                if (calendarPortabilidad.compareTo(calendar) >= 0) {
                    newLine.setPortabilityDate(masmovilDateFormat.format(calendarPortabilidad.getTime()));
                }
            }
        } catch (ParseException e) {
            throw new DataErrorException(e);
        }
    }

    private void configureTitular(ClienteCCDTO cliente, Map<Long, String> attributes, NewLineRequestLineInfo newLine) {

        if (esOtroElTitularDeLinea(attributes)) {

            newLine.setDocid(attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_ID));

            newLine.setDocumentType(getDocumentTypeEnum(attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_TIPO)));

            if (newLine.getDocumentType().equals(DocumentTypeEnum.CIF)) {
                newLine.setCorporateName(attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NOMBRE));
            } else {
                newLine.setName(attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NOMBRE));

                String primerApellidoTitular = attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_PRIMER_APELLIDO);
                if (!StringUtils.isBlank(primerApellidoTitular)) {
                    newLine.setSurname(primerApellidoTitular);
                }
                primerApellidoTitular = null;

                String segundoApellidoTitular = attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_SEGUNDO_APELLIDO);
                if (!StringUtils.isBlank(segundoApellidoTitular)) {
                    if (StringUtils.isBlank(newLine.getSurname())) {
                        newLine.setSurname(segundoApellidoTitular);
                    } else {
                        newLine.setSurname(newLine.getSurname() + " " + segundoApellidoTitular);
                    }
                }
                segundoApellidoTitular = null;
            }

            if (newLine.getDocumentType().equals(DocumentTypeEnum.PASAPORTE)) {
                String nacionalidad = attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NACIONALIDAD);
                if (!StringUtils.isBlank(nacionalidad)) {
                    newLine.setDonorCountry(nacionalidad);
                }
                nacionalidad = null;
            }

        } else {
            newLine.setDocid(cliente.getTxtIndfiscal());
            newLine.setDocumentType(getDocumentTypeEnum(cliente));

            if (newLine.getDocumentType().equals(DocumentTypeEnum.CIF)) {
                newLine.setCorporateName(cliente.getName());
            } else {
                newLine.setName(cliente.getTxtNombre());

                if (!StringUtils.isBlank(cliente.getTxtApellido())) {
                    newLine.setSurname(cliente.getTxtApellido());
                }

                if (!StringUtils.isBlank(cliente.getTxtLastApellido())) {
                    if (StringUtils.isBlank(newLine.getSurname())) {
                        newLine.setSurname(cliente.getTxtLastApellido());
                    } else {
                        newLine.setSurname(newLine.getSurname() + " " + cliente.getTxtLastApellido());
                    }
                }
            }

            if (newLine.getDocumentType().equals(DocumentTypeEnum.PASAPORTE)) {
                newLine.setDonorCountry(cliente.getNacionalidad().getCodIso());
            }
        }
    }

    private boolean esOtroElTitularDeLinea(Map<Long, String> attributes) {
        String otroTitular = attributes.get(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR);
        return !StringUtils.isBlank(otroTitular) && UtilsEnum.instance.esConfirmacionPositiva(otroTitular);
    }

    private boolean esPortabilidadLineaPrepago(Map<Long, String> attributes) {
        String prepago = attributes.get(Constantes.Atributos.Telefonia.MOVIL_PREPAGO);
        return !StringUtils.isBlank(prepago) && UtilsEnum.instance.esConfirmacionPositiva(prepago);
    }

    private DocumentTypeEnum getDocumentTypeEnum(String documentType) {
        for (DocumentTypeEnum type : DocumentTypeEnum.values()) {
            if (type.name().equalsIgnoreCase(documentType))
                return type;
        }
        return DocumentTypeEnum.NIF;
    }

    private DocumentTypeEnum getDocumentTypeEnum(ClienteCCDTO customer) {
        if (customer.getTipoIdentificador() != null && customer.getTipoIdentificador().getId() != null) {
            TipoIdentificacionEnum tipoDocumentoGossan = TipoIdentificacionEnum.inverse(customer.getTipoIdentificador().getId());
            if (TipoIdentificacionEnum.CIF.equals(tipoDocumentoGossan))
                return DocumentTypeEnum.CIF;
            else if (TipoIdentificacionEnum.NIE.equals(tipoDocumentoGossan))
                return DocumentTypeEnum.NIE;
            else if (TipoIdentificacionEnum.PASAPORTE.equals(tipoDocumentoGossan))
                return DocumentTypeEnum.PASAPORTE;
        }
        return DocumentTypeEnum.NIF;
    }
}
