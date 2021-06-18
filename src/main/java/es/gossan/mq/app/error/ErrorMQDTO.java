package es.gossan.mq.app.error;

public class ErrorMQDTO {

    private String name;
    private String detail;

    ErrorMQDTO() {
        this(null, null);
    }

    ErrorMQDTO(String name, String detail) {
        this.name = name;
        this.detail = detail;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

}
