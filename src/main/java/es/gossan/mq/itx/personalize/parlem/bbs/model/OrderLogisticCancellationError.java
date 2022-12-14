package es.gossan.mq.itx.personalize.parlem.bbs.model;

import java.util.Objects;

/**
 * Se envía cuando BSS recibe un error al cancelar una orden de distribución logística
 */
public class OrderLogisticCancellationError extends Order {
    /**
     * Reason. Values: "UNKNOWN", "INVALID_STATUS"
     */
    private String reason;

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
        OrderLogisticCancellationError selfObject = (OrderLogisticCancellationError) o;
        return Objects.equals(this.reason, selfObject.reason) //
                && super.equals(o);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reason, super.hashCode());
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("class " + this.getClass().getName() + " {\n");
        sb.append("    reason: ").append(toIndentedString(reason)).append("\n");
        sb.append("    super: ").append(super.toString()).append("\n");
        sb.append("}");
        return sb.toString();
    }
}
