package es.gossan.mq.it.thirdparties.model;

import java.time.LocalDate;

public class LineInfo {

    public enum Status {
        ACTIVE, IN_PROGRESS, REJECTED, LOW
    };

    public enum Action {
        NEW_LINE, PORT_LINE
    };

    private String id;
    private String customerId;
    private String phone;
    private String iccid;
    private Action action;
    private Status status;
    private LocalDate portDate;
    private String statusDetail;

    public LineInfo() {

    }

    public LineInfo(Action action) {
        this.action = action;
    }

    public LineInfo(Action action, Status status, String phone) {
        this.action = action;
        this.status = status;
        this.phone = phone;
    }

    public LocalDate getPortDate() {
        return portDate;
    }

    public void setPortDate(LocalDate portDate) {
        this.portDate = portDate;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getIccid() {
        return iccid;
    }

    public void setIccid(String iccid) {
        this.iccid = iccid;
    }

    public Action getAction() {
        return action;
    }

    public void setAction(Action action) {
        this.action = action;
    }

    public String getStatusDetail() {
        return statusDetail;
    }

    public void setStatusDetail(String statusDetail) {
        this.statusDetail = statusDetail;
    }

}
