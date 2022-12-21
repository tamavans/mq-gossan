package es.gossan.mq.itx.personalize.parlem.bbs.model;

import java.util.Date;
import java.util.Objects;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import es.gossan.mq.itx.personalize.parlem.bbs.databind.CustomJsonDateDeserializer;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.CustomJsonDateSerializer;

public class Notification {
    /**
     * Instante en que se ha generado la notificación. Ej: 20140904T114537
     */
    @JsonSerialize(using = CustomJsonDateSerializer.class)
    @JsonDeserialize(using = CustomJsonDateDeserializer.class)
    private Date dateTime;
    /**
     * Notification version
     */
    private int version;
    /**
     * Notification id
     */
    private long sequence;
    /**
     * Notification type for example Portability
     */
    private NotificationTypeEnum type;
    /**
     * Notification subtype id. For example: 001 (subtype port-in)
     */
    private int subTypeCode;
    /**
     * Notification information. The format of each notifications type is described in the following points.
     */
    private String info;
    /**
     * Indica las veces que se ha ejecutado el mensaje
     */
    private Integer codExecution;

    public Date getDateTime() {
        return dateTime;
    }

    public void setDateTime(Date dateTime) {
        this.dateTime = dateTime;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public long getSequence() {
        return sequence;
    }

    public void setSequence(long sequence) {
        this.sequence = sequence;
    }

    public NotificationTypeEnum getType() {
        return type;
    }

    public void setType(NotificationTypeEnum type) {
        this.type = type;
    }

    public int getSubTypeCode() {
        return subTypeCode;
    }

    public void setSubTypeCode(int subTypeCode) {
        this.subTypeCode = subTypeCode;
    }

    public String getInfo() {
        return info;
    }

    public void setInfo(String info) {
        this.info = info;
    }

    public Integer getCodExecution() {
        return codExecution;
    }

    public void setCodExecution(Integer codExecution) {
        this.codExecution = codExecution;
    }

    @Override
    public boolean equals(java.lang.Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Notification selfObject = (Notification) o;
        return Objects.equals(this.dateTime, selfObject.dateTime) //
                && Objects.equals(this.version, selfObject.version) //
                && Objects.equals(this.sequence, selfObject.sequence) //
                && Objects.equals(this.type, selfObject.type) //
                && Objects.equals(this.subTypeCode, selfObject.subTypeCode) //
                && Objects.equals(this.info, selfObject.info) //
                && Objects.equals(this.codExecution, selfObject.codExecution);
    }

    @Override
    public int hashCode() {
        return Objects.hash(dateTime, version, sequence, type, subTypeCode, info, codExecution);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("class " + this.getClass().getName() + " {\n");
        sb.append("    dateTime: ").append(toIndentedString(dateTime)).append("\n");
        sb.append("    version: ").append(toIndentedString(version)).append("\n");
        sb.append("    sequence: ").append(toIndentedString(sequence)).append("\n");
        sb.append("    type: ").append(toIndentedString(type)).append("\n");
        sb.append("    subTypeCodeo: ").append(toIndentedString(subTypeCode)).append("\n");
        sb.append("    info: ").append(toIndentedString(info)).append("\n");
        sb.append("    codExecution: ").append(toIndentedString(codExecution)).append("\n");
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
