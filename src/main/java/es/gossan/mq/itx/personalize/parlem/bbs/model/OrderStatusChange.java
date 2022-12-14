package es.gossan.mq.itx.personalize.parlem.bbs.model;

import java.util.Date;
import java.util.Objects;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import es.gossan.mq.itx.personalize.parlem.bbs.databind.CustomJsonDateDeserializer;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.CustomJsonDateSerializer;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.OrderStatusChangeDistributionStatusEnumDeserializer;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.OrderStatusChangeDistributionStatusEnumSerializer;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.OrderStatusChangeStatusEnumDeserializer;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.OrderStatusChangeStatusEnumSerializer;

/**
 * Estas notificaciones se envían cuando el estado (estado principal y de distribución) del pedido ha cambiado.
 */
public class OrderStatusChange extends Order {
    /**
     * Main status. Values: 0=Open, 1=Confirmed, 2=Checking, 3=Pending verification, 4=Verified, 5=Processing, 6=Closed, 7=Cancelled, 8=Failed
     */
    @JsonSerialize(using = OrderStatusChangeStatusEnumSerializer.class)
    @JsonDeserialize(using = OrderStatusChangeStatusEnumDeserializer.class)
    private OrderStatusChangeStatusEnum status;
    /**
     * Distribution status. Values: 0=Assembling, 1=Ready, 2=Sent, 3=Delivered, 4=Returned, 5 = manual-pending
     */
    @JsonSerialize(using = OrderStatusChangeDistributionStatusEnumSerializer.class)
    @JsonDeserialize(using = OrderStatusChangeDistributionStatusEnumDeserializer.class)
    private OrderStatusChangeDistributionStatusEnum distributionStatus;
    /**
     * ICC of the order (only if this value is available)
     */
    private String icc;
    /**
     * Status from provider: "inProgress", "completed"...
     */
    private String providerStatus;
    /**
     * Message from provider associated with the change status
     */
    private String providerObservations;
    /**
     * Provider delivery date
     */
    @JsonSerialize(using = CustomJsonDateSerializer.class)
    @JsonDeserialize(using = CustomJsonDateDeserializer.class)
    private Date providerDeliveryDate;
    /**
     * Provider completed date
     */
    @JsonSerialize(using = CustomJsonDateSerializer.class)
    @JsonDeserialize(using = CustomJsonDateDeserializer.class)
    private Date providerCompletedDate;

    public OrderStatusChangeStatusEnum getStatus() {
        return status;
    }

    public void setStatus(OrderStatusChangeStatusEnum status) {
        this.status = status;
    }

    public OrderStatusChangeDistributionStatusEnum getDistributionStatus() {
        return distributionStatus;
    }

    public void setDistributionStatus(OrderStatusChangeDistributionStatusEnum distributionStatus) {
        this.distributionStatus = distributionStatus;
    }

    public String getIcc() {
        return icc;
    }

    public void setIcc(String icc) {
        this.icc = icc;
    }

    public String getProviderStatus() {
        return providerStatus;
    }

    public void setProviderStatus(String providerStatus) {
        this.providerStatus = providerStatus;
    }

    public String getProviderObservations() {
        return providerObservations;
    }

    public void setProviderObservations(String providerObservations) {
        this.providerObservations = providerObservations;
    }

    public Date getProviderDeliveryDate() {
        return providerDeliveryDate;
    }

    public void setProviderDeliveryDate(Date providerDeliveryDate) {
        this.providerDeliveryDate = providerDeliveryDate;
    }

    public Date getProviderCompletedDate() {
        return providerCompletedDate;
    }

    public void setProviderCompletedDate(Date providerCompletedDate) {
        this.providerCompletedDate = providerCompletedDate;
    }

    @Override
    public boolean equals(java.lang.Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OrderStatusChange selfObject = (OrderStatusChange) o;
        return Objects.equals(this.status, selfObject.status) //
                && Objects.equals(this.distributionStatus, selfObject.distributionStatus) //
                && Objects.equals(this.icc, selfObject.icc) //
                && Objects.equals(this.providerStatus, selfObject.providerStatus) //
                && Objects.equals(this.providerObservations, selfObject.providerObservations)//
                && super.equals(o);
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, distributionStatus, icc, providerStatus, providerObservations, super.hashCode());
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("class " + this.getClass().getName() + " {\n");
        sb.append("    status: ").append(toIndentedString(status)).append("\n");
        sb.append("    distributionStatus: ").append(toIndentedString(distributionStatus)).append("\n");
        sb.append("    icc: ").append(toIndentedString(icc)).append("\n");
        sb.append("    providerStatus: ").append(toIndentedString(providerStatus)).append("\n");
        sb.append("    providerObservations: ").append(toIndentedString(providerObservations)).append("\n");
        sb.append("    super: ").append(toIndentedString(super.toString())).append("\n");
        sb.append("}");
        return sb.toString();
    }
}
