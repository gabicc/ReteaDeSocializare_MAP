package social_network.exceptions;

public class RaportException extends RuntimeException {
    public RaportException(String messsage) {
        super(messsage);
    }

    public RaportException(String message, Throwable cause) {
        super(message, cause);
    }
}
