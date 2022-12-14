package es.gossan.mq.itx.personalize.parlem.bbs.model;

import java.util.Objects;

/**
 * Se envía cuando se produce una modificación de datos de Suscriptor en BSS y se refleja en un pedido que se encuentra en distribución
 */
public class OrderLogisticOrderChanges extends Order {
    /**
     * Result of the changes Values: OK, NOK.
     */
    private String result;

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    @Override
    public boolean equals(java.lang.Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OrderLogisticOrderChanges selfObject = (OrderLogisticOrderChanges) o;
        return Objects.equals(this.result, selfObject.result) //
                && super.equals(o);
    }

    @Override
    public int hashCode() {
        return Objects.hash(result, super.hashCode());
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("class " + this.getClass().getName() + " {\n");
        sb.append("    result: ").append(toIndentedString(result)).append("\n");
        sb.append("    super: ").append(super.toString()).append("\n");
        sb.append("}");
        return sb.toString();
    }
}
