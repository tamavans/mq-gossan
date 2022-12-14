package es.gossan.mq.itx.personalize.parlem.bbs.model;

import java.util.Objects;

public class PortabilityPortIn extends Portability {
    /**
     * Numeric POS ID.
     */
    private Integer idPos;

    public Integer getIdPos() {
        return idPos;
    }

    public void setIdPos(Integer idPos) {
        this.idPos = idPos;
    }

    @Override
    public boolean equals(java.lang.Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        PortabilityPortIn selfObject = (PortabilityPortIn) o;
        return Objects.equals(this.idPos, selfObject.idPos) //
                && super.equals(o);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPos, super.hashCode());
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("class " + this.getClass().getName() + " {\n");
        sb.append("    idPos: ").append(toIndentedString(idPos)).append("\n");
        sb.append("    super: ").append(toIndentedString(super.toString())).append("\n");
        sb.append("}");
        return sb.toString();
    }
}
