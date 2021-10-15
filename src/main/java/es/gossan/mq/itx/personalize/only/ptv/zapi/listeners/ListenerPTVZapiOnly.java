package es.gossan.mq.itx.personalize.only.ptv.zapi.listeners;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.ptv.zapi.listeners.ListenerPTVZapi;

@Component("listenerPTVZapiOnly")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ListenerPTVZapiOnly extends ListenerPTVZapi {

    @Autowired
    public ListenerPTVZapiOnly() {
        super(false);
    }

    @Override
    protected Map<String, Object> configParamsTemplate(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        Map<String, Object> paramsTemplate = super.configParamsTemplate(cliente, abonado);

        if (cliente.getCatCliente().getId() == 1) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Martiatel");
        } else if (cliente.getCatCliente().getId() == 2) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Pueblatel");
        } else if (cliente.getCatCliente().getId() == 3) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Canal4Moron");
        } else if (cliente.getCatCliente().getId() == 4) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Telecartagena");
        } else if (cliente.getCatCliente().getId() == 5) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Ursotel");
        } else if (cliente.getCatCliente().getId() == 6) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Valenciacable");
        } else if (cliente.getCatCliente().getId() == 7) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Teleaguilas");
        } else if (cliente.getCatCliente().getId() == 8) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Novatel");
        } else if (cliente.getCatCliente().getId() == 9) {
            throw new DataErrorException("Categoría no válida: " + cliente.getCatCliente().getId());
        } else if (cliente.getCatCliente().getId() == 10) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Arcotel");
        } else if (cliente.getCatCliente().getId() == 11) {
            paramsTemplate.put("MARCACOMERCIAL_TXT_CODCATCLIENTE", "Molinafibra");
        } else {
            throw new DataErrorException("Categoría no válida: " + cliente.getCatCliente().getId());
        }

        if (gsParamService.find("IMPRESION_TLF_ATCLIENTE_" + cliente.getCatCliente().getName().replace(" ", "_")).isPresent()) {
            paramsTemplate.put("IMPRESION_TLF_ATCLIENTE_TXT_CODCATCLIENTE",
                    gsParamService.find("IMPRESION_TLF_ATCLIENTE_" + cliente.getCatCliente().getName().replace(" ", "_")).get().getValor());
        } else {
            paramsTemplate.put("IMPRESION_TLF_ATCLIENTE_TXT_CODCATCLIENTE", "");
        }

        return paramsTemplate;
    }
}
