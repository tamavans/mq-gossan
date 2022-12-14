package es.gossan.mq.itx.personalize.parlem.bbs.model;

import java.util.Date;
import java.util.Objects;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import es.gossan.mq.itx.personalize.parlem.bbs.databind.CustomJsonDateDeserializer;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.CustomJsonDateSerializer;

public class Portability {
    /**
     * The phone number that is going to be ported in
     */
    private String msisdn;
    /**
     * Central Node id. Example 00756511140321103200002
     */
    private String centralNodeID;
    /**
     * Port-in ID in BSS. Example: PORTIN666666660_1395681062079
     */
    private String bssPortaRef;
    /**
     * Scheduled processing date or once executed the actually processing date.
     */
    @JsonSerialize(using = CustomJsonDateSerializer.class)
    @JsonDeserialize(using = CustomJsonDateDeserializer.class)
    private Date windowTime;
    /**
     * Port-Int --> Previous Status. Possible values: [unknown | checking | configuring | configured | requested | answered | processing ]
     * 
     * Port-Out --> Status before notified change. Possible values [unknown | checking | requested | processing]
     * 
     * Cancelled --> Status before notified change. Possible values: [unknown | configuring | configured | requested | answered | processing ]
     */
    private String oldStatus;
    /**
     * Port-Int --> New Status. Possible values: [configuring | configured | requested | answered | processing | processed | failed]
     * 
     * Port-Out --> Status after notified change. Possible values: [requested | processing | processed | failed]
     * 
     * Cancelled --> Status after notified change. Posibles valores: [cancelled]
     */
    private String newStatus;
    /**
     * Port-Int --> Error message. It only has value if the new status is failed. Example: "REJ: The donor operator has rejected the portability
     * [RECH_IDENT]"
     * 
     * Port-Out --> Error message. Only if status is faild . Es: "REJ: The donor operator has rejected the portability [RECH_NORES]"
     * 
     * Cancelled --> Cancellation reason description. Ex: "CANC_TECNI"
     */
    private String msg;
    /**
     * Port Int --> Remote operator ID (Port-in donor). Port Out --> Remote operator identifier
     */
    private String remoteIdo;
    /**
     * Port Int --> Remote operator NRN (Port-in donor). Port Out --> Remote operator NRN
     */
    private String remoteNrn;
    /**
     * Brand ID.
     */
    private String brandID;

    public String getMsisdn() {
        return msisdn;
    }

    public void setMsisdn(String msisdn) {
        this.msisdn = msisdn;
    }

    public String getCentralNodeID() {
        return centralNodeID;
    }

    public void setCentralNodeID(String centralNodeID) {
        this.centralNodeID = centralNodeID;
    }

    public String getBssPortaRef() {
        return bssPortaRef;
    }

    public void setBssPortaRef(String bssPortaRef) {
        this.bssPortaRef = bssPortaRef;
    }

    public Date getWindowTime() {
        return windowTime;
    }

    public void setWindowTime(Date windowTime) {
        this.windowTime = windowTime;
    }

    public String getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(String oldStatus) {
        this.oldStatus = oldStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public String getRemoteIdo() {
        return remoteIdo;
    }

    public void setRemoteIdo(String remoteIdo) {
        this.remoteIdo = remoteIdo;
    }

    public String getRemoteNrn() {
        return remoteNrn;
    }

    public void setRemoteNrn(String remoteNrn) {
        this.remoteNrn = remoteNrn;
    }

    public String getBrandID() {
        return brandID;
    }

    public void setBrandID(String brandID) {
        this.brandID = brandID;
    }

    @Override
    public boolean equals(java.lang.Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Portability selfObject = (Portability) o;
        return Objects.equals(this.msisdn, selfObject.msisdn) //
                && Objects.equals(this.centralNodeID, selfObject.centralNodeID) //
                && Objects.equals(this.bssPortaRef, selfObject.bssPortaRef) //
                && Objects.equals(this.windowTime, selfObject.windowTime) //
                && Objects.equals(this.oldStatus, selfObject.oldStatus) //
                && Objects.equals(this.newStatus, selfObject.newStatus) //
                && Objects.equals(this.msg, selfObject.msg) //
                && Objects.equals(this.remoteIdo, selfObject.remoteIdo) //
                && Objects.equals(this.remoteNrn, selfObject.remoteNrn) //
                && Objects.equals(this.brandID, selfObject.brandID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(msisdn, centralNodeID, bssPortaRef, windowTime, oldStatus, newStatus, msg, remoteIdo, remoteNrn, brandID);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("class " + this.getClass().getName() + " {\n");
        sb.append("    msisdn: ").append(toIndentedString(msisdn)).append("\n");
        sb.append("    centralNodeID: ").append(toIndentedString(centralNodeID)).append("\n");
        sb.append("    bssPortaRef: ").append(toIndentedString(bssPortaRef)).append("\n");
        sb.append("    windowTime: ").append(toIndentedString(windowTime)).append("\n");
        sb.append("    oldStatus: ").append(toIndentedString(oldStatus)).append("\n");
        sb.append("    newStatus: ").append(toIndentedString(newStatus)).append("\n");
        sb.append("    msg: ").append(toIndentedString(msg)).append("\n");
        sb.append("    remoteIdo: ").append(toIndentedString(remoteIdo)).append("\n");
        sb.append("    remoteNrn: ").append(toIndentedString(remoteNrn)).append("\n");
        sb.append("    brandID: ").append(toIndentedString(brandID)).append("\n");
        sb.append("}");
        return sb.toString();
    }

    /**
     * Convert the given object to string with each line indented by 4 spaces (except the first line).
     */
    protected String toIndentedString(java.lang.Object o) {
        if (o == null) {
            return "null";
        }
        return o.toString().replace("\n", "\n    ");
    }
}
