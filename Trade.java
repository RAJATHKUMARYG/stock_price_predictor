import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Trade {
    private final String symbol;
    private final String action;
    private final int quantity;
    private final double price;
    private final String dateTime;

    public Trade(String symbol, String action, int quantity, double price) {
        this.symbol = symbol;
        this.action = action;
        this.quantity = quantity;
        this.price = price;
        this.dateTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public String getSymbol() {
        return symbol;
    }

    public String getAction() {
        return action;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getPrice() {
        return price;
    }

    public String getDateTime() {
        return dateTime;
    }
}
