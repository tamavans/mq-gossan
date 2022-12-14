package es.gossan.mq.itx.personalize.parlem.bbs.model;

import java.util.Objects;

public class Order {
    /**
     * Subscription identifier
     */
    private String subscriptionID;
    /**
     * Order identifier
     */
    private Long orderId;
    /**
     * Order type. values: "retail", "retail_portin", "retail_portout"
     */
    private String orderType;
    /**
     * Id externo asociado al Order
     */
    private String externalID;
    /**
     * Delivery type (0=Sale without delivery, 1=Sale with delivery)
     */
    private Integer deliveryType;
    /**
     * PoS identifier
     */
    private String pos;
    /**
     * Channel type related to the order
     */
    private Byte salesChannel;
    /**
     * Product type. Values "subscriptionInitial", "change-package", "change-sim". If there are more than a product separator will be |
     */
    private String packageType;
    /**
     * Product indentifier. If there are more than 1 package separator will be "|".
     */
    private String packageID;

    public String getSubscriptionID() {
        return subscriptionID;
    }

    public void setSubscriptionID(String subscriptionID) {
        this.subscriptionID = subscriptionID;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getOrderType() {
        return orderType;
    }

    public void setOrderType(String orderType) {
        this.orderType = orderType;
    }

    public String getExternalID() {
        return externalID;
    }

    public void setExternalID(String externalID) {
        this.externalID = externalID;
    }

    public Integer getDeliveryType() {
        return deliveryType;
    }

    public void setDeliveryType(Integer deliveryType) {
        this.deliveryType = deliveryType;
    }

    public String getPos() {
        return pos;
    }

    public void setPos(String pos) {
        this.pos = pos;
    }

    public Byte getSalesChannel() {
        return salesChannel;
    }

    public void setSalesChannel(Byte salesChannel) {
        this.salesChannel = salesChannel;
    }

    public String getPackageType() {
        return packageType;
    }

    public void setPackageType(String packageType) {
        this.packageType = packageType;
    }

    public String getPackageID() {
        return packageID;
    }

    public void setPackageID(String packageID) {
        this.packageID = packageID;
    }

    @Override
    public boolean equals(java.lang.Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Order selfObject = (Order) o;
        return Objects.equals(this.subscriptionID, selfObject.subscriptionID) //
                && Objects.equals(this.orderId, selfObject.orderId) //
                && Objects.equals(this.orderType, selfObject.orderType) //
                && Objects.equals(this.externalID, selfObject.externalID) //
                && Objects.equals(this.deliveryType, selfObject.deliveryType) //
                && Objects.equals(this.pos, selfObject.pos) //
                && Objects.equals(this.salesChannel, selfObject.salesChannel) //
                && Objects.equals(this.packageType, selfObject.packageType) //
                && Objects.equals(this.packageID, selfObject.packageID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(subscriptionID, orderId, orderType, externalID, deliveryType, pos, salesChannel, packageType, packageID);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("class " + this.getClass().getName() + " {\n");
        sb.append("    subscriptionID: ").append(toIndentedString(subscriptionID)).append("\n");
        sb.append("    orderId: ").append(toIndentedString(orderId)).append("\n");
        sb.append("    orderType: ").append(toIndentedString(orderType)).append("\n");
        sb.append("    externalID: ").append(toIndentedString(externalID)).append("\n");
        sb.append("    deliveryType: ").append(toIndentedString(deliveryType)).append("\n");
        sb.append("    pos: ").append(toIndentedString(pos)).append("\n");
        sb.append("    salesChannel: ").append(toIndentedString(salesChannel)).append("\n");
        sb.append("    packageType: ").append(toIndentedString(packageType)).append("\n");
        sb.append("    packageID: ").append(toIndentedString(packageID)).append("\n");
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
