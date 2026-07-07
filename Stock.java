public class Stock {
    private final String symbol;
    private final String name;
    private final double price;
    private final double dailyChange;

    public Stock(String symbol, String name, double price, double dailyChange) {
        this.symbol = symbol;
        this.name = name;
        this.price = price;
        this.dailyChange = dailyChange;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public double getDailyChange() {
        return dailyChange;
    }
}
