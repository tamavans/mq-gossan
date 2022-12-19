package es.gossan.mq.itx.personalize.parlem.bbs.model;

import java.util.Date;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import es.gossan.mq.itx.personalize.parlem.bbs.databind.CustomJsonDateDeserializer;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.CustomJsonDateSerializer;

public class SubscriptionStatus {
    /**
     * Brand ID.
     */
    private String brandID;
    /**
     * Subscription Identifier Example: SID1652187_TS1553788468548_4
     */
    @JsonAlias({ "SID" })
    private String sid;
    /**
     * Subscription external identifier
     */
    private String externalID;
    /**
     * Change date.
     */
    @JsonSerialize(using = CustomJsonDateSerializer.class)
    @JsonDeserialize(using = CustomJsonDateDeserializer.class)
    private Date changeDate;
    /**
     * Change status origin (0 from BSS, 1 from network)
     */
    private Byte origin;
    /**
     * Old subscription Status (See BSS status)
     */
    private Byte oldStatus;
    /**
     * New subscription Status (See BSS status)
     */
    private Byte newStatus;
    /**
     * Old subscription computed Status (See Computed status)
     */
    private Byte oldComputedStatus;
    /**
     * New subscription computed Status (See Computed status)
     */
    private Byte newComputedStatus;
    /**
     * Change status reason
     */
    private String reason;

    public String getBrandID() {
        return brandID;
    }

    public void setBrandID(String brandID) {
        this.brandID = brandID;
    }

    public String getSid() {
        return sid;
    }

    public void setSid(String sid) {
        this.sid = sid;
    }

    public String getExternalID() {
        return externalID;
    }

    public void setExternalID(String externalID) {
        this.externalID = externalID;
    }

    public Date getChangeDate() {
        return changeDate;
    }

    public void setChangeDate(Date changeDate) {
        this.changeDate = changeDate;
    }

    public Byte getOrigin() {
        return origin;
    }

    public void setOrigin(Byte origin) {
        this.origin = origin;
    }

    public Byte getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(Byte oldStatus) {
        this.oldStatus = oldStatus;
    }

    public Byte getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(Byte newStatus) {
        this.newStatus = newStatus;
    }

    public Byte getOldComputedStatus() {
        return oldComputedStatus;
    }

    public void setOldComputedStatus(Byte oldComputedStatus) {
        this.oldComputedStatus = oldComputedStatus;
    }

    public Byte getNewComputedStatus() {
        return newComputedStatus;
    }

    public void setNewComputedStatus(Byte newComputedStatus) {
        this.newComputedStatus = newComputedStatus;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    @Override
    public boolean equals(java.lang.Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SubscriptionStatus selfObject = (SubscriptionStatus) o;
        return Objects.equals(this.brandID, selfObject.brandID) //
                && Objects.equals(this.sid, selfObject.sid) //
                && Objects.equals(this.externalID, selfObject.externalID) //
                && Objects.equals(this.changeDate, selfObject.changeDate) //
                && Objects.equals(this.origin, selfObject.origin) //
                && Objects.equals(this.oldStatus, selfObject.oldStatus) //
                && Objects.equals(this.newStatus, selfObject.newStatus) //
                && Objects.equals(this.oldComputedStatus, selfObject.oldComputedStatus) //
                && Objects.equals(this.newComputedStatus, selfObject.newComputedStatus) //
                && Objects.equals(this.reason, selfObject.reason);
    }

    @Override
    public int hashCode() {
        return Objects.hash(brandID, sid, externalID, changeDate, origin, oldStatus, newStatus, oldComputedStatus, reason);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("class " + this.getClass().getName() + " {\n");
        sb.append("    brandID: ").append(toIndentedString(brandID)).append("\n");
        sb.append("    sid: ").append(toIndentedString(sid)).append("\n");
        sb.append("    externalID: ").append(toIndentedString(externalID)).append("\n");
        sb.append("    changeDate: ").append(toIndentedString(changeDate)).append("\n");
        sb.append("    origin: ").append(toIndentedString(origin)).append("\n");
        sb.append("    oldStatus: ").append(toIndentedString(oldStatus)).append("\n");
        sb.append("    newStatus: ").append(toIndentedString(newStatus)).append("\n");
        sb.append("    oldComputedStatus: ").append(toIndentedString(oldComputedStatus)).append("\n");
        sb.append("    newComputedStatus: ").append(toIndentedString(newComputedStatus)).append("\n");
        sb.append("    reason: ").append(toIndentedString(reason)).append("\n");
        sb.append("}");
        return sb.toString();
    }

    /**
     * Convert the given object to string with each line indented by 4 spaces (except the first line).
     */
    private String toIndentedString(java.lang.Object o) {
        if (o == null) {
            return "null";
        }
        return o.toString().replace("\n", "\n    ");
    }
}
