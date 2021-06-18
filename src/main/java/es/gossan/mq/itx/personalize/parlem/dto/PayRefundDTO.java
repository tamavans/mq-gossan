package es.gossan.mq.itx.personalize.parlem.dto;

import java.util.Date;

public class PayRefundDTO {
    private String idGossan;
    private String idMotive;
    private Double amount;
    private Date date;

    public PayRefundDTO() {

    }

    public String getIdGossan() {
        return idGossan;
    }

    public void setIdGossan(String idGossan) {
        this.idGossan = idGossan;
    }

    public String getIdMotive() {
        return idMotive;
    }

    public void setIdMotive(String idMotive) {
        this.idMotive = idMotive;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public Date getDate() {
        return date;
    }

    public void setDate(Date date) {
        this.date = date;
    }
}
