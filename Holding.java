public class Holding {
    private final String symbol;
    private final int shares;
    private final double averagePrice;

    public Holding(String symbol, int shares, double averagePrice) {
        this.symbol = symbol;
        this.shares = shares;
        this.averagePrice = averagePrice;
    }

    public String getSymbol() {
        return symbol;
    }

    public int getShares() {
        return shares;
    }

    public double getAveragePrice() {
        return averagePrice;
    }

    public double getValue() {
        return shares * averagePrice;
    }
}
