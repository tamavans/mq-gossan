package es.gossan.mq.it.thirdparties.model;

import java.util.Date;

public class FtthInfo {

    public enum Status {
        ACTIVE, IN_PROGRESS, REJECTED, LOW
    };

    private String id;
    private String customerId;
    private Status status;
    private Date activeDate;

    public FtthInfo() {
    }

    public FtthInfo(Status status) {
        this.status = status;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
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

    public Date getActiveDate() {
        return activeDate;
    }

    public void setActiveDate(Date activeDate) {
        this.activeDate = activeDate;
    }

}
