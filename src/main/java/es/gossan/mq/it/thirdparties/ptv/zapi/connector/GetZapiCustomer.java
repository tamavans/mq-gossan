package es.gossan.mq.it.thirdparties.ptv.zapi.connector;

import java.text.SimpleDateFormat;
import java.util.Date;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.utils.validate.EmailValidator;
import es.gossan.common.utils.validate.ValidateCIFNIF;
import es.gossan.it.zapi.model.CreateCustomer;
import es.gossan.mq.app.util.MailParser;
import es.gossan.mq.it.data.exception.DataErrorException;

public enum GetZapiCustomer {
    FROM;

    private SimpleDateFormat dateFomat;

    public CreateCustomer customer(ClienteCCDTO customer) throws DataErrorException {

        validaciones(customer);

        CreateCustomer zapiCustomer = new CreateCustomer();

        zapiCustomer.setNombre(customer.getTxtNombre());
        zapiCustomer.setApellido1(StringUtils.isBlank(customer.getTxtApellido()) ? "-" : customer.getTxtApellido());
        zapiCustomer.setApellido2(StringUtils.isBlank(customer.getTxtLastApellido()) ? "-" : customer.getTxtLastApellido());

        zapiCustomer.setDocumento(customer.getTxtIndfiscal());
        zapiCustomer.setTipoDocumento(typeFiscalId(customer));

        zapiCustomer.setFechaNacimiento(formatDate(customer.getFecNacimiento()));

        zapiCustomer.setTipoRiesgo(getTipoTercero(customer));

        zapiCustomer.setPais("0");
        zapiCustomer.setEmail(getFirstMail(customer.getTxtEmail()));
        zapiCustomer.setDireccion(zapiCustomer.getEmail());

        return zapiCustomer;
    }

    private String formatDate(Date date) {
        if (date == null)
            return null;

        if (dateFomat == null)
            dateFomat = new SimpleDateFormat("yyyyMMdd");
        return dateFomat.format(date);
    }

    private void validaciones(ClienteCCDTO customer) throws DataErrorException {
        if (customer.getTxtIndfiscal() == null || !isValidTxtIndFiscal(customer.getTxtIndfiscal())) {
            throw new DataErrorException("Identificación fiscal no válida");
        }

        if (customer.getTxtEmail() == null || !EmailValidator.instance.validarMail(customer.getTxtEmail())) {
            throw new DataErrorException("Email no válido");
        }
    }

    private boolean isValidTxtIndFiscal(String txtIndFiscal) {
        boolean valid = ValidateCIFNIF.instance.validateNIF(txtIndFiscal);

        if (!valid) {
            valid = ValidateCIFNIF.instance.validateCIF(txtIndFiscal);
        }

        if (!valid) {
            valid = ValidateCIFNIF.instance.validateNIE(txtIndFiscal);
        }

        return valid;
    }

    private String typeFiscalId(ClienteCCDTO customer) {
        if (customer.getTipoIdentificador().getId() == TipoIdentificacionEnum.DNI.getValue()
                || customer.getTipoIdentificador().getId() == TipoIdentificacionEnum.NIF.getValue()) {
            return "N";
        } else if (customer.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            return "C";
        } else {
            return "P";
        }
    }

    private String getTipoTercero(ClienteCCDTO customer) {
        // A = Autonomo
        // S = Sociedad
        // R = Residencial

        if (customer.getTipoIdentificador().getId() == TipoIdentificacionEnum.CIF.getValue()) {
            return "S";
        }
        return "R";
    }

    private String getFirstMail(String mails) {
        String[] aviableMails = MailParser.GET.mails(mails);
        if (aviableMails.length > 0)
            return aviableMails[0];
        return null;
    }
}
