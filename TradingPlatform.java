import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TradingPlatform {
    private final Map<String, Holding> holdings = new HashMap<>();
    private final List<Trade> trades = new ArrayList<>();
    private final List<Stock> marketStocks = List.of(
            new Stock("AAPL", "Apple Inc.", 174.12, 1.05),
            new Stock("MSFT", "Microsoft Corp.", 337.98, -0.88),
            new Stock("GOOGL", "Alphabet Inc.", 151.75, 0.74),
            new Stock("AMZN", "Amazon.com Inc.", 146.03, -0.35),
            new Stock("TSLA", "Tesla Inc.", 296.52, 2.16)
    );
    private double cash = 10000.00;

    public List<Stock> getMarketStocks() {
        return marketStocks;
    }

    public double getCash() {
        return cash;
    }

    public double getPortfolioValue() {
        return holdings.values().stream().mapToDouble(Holding::getValue).sum();
    }

    public int getHoldingsCount() {
        return holdings.size();
    }

    public List<Holding> getHoldings() {
        return new ArrayList<>(holdings.values());
    }

    public List<Trade> getTrades() {
        return trades;
    }

    public String executeTrade(String action, String symbol, int quantity) {
        if (quantity <= 0) {
            return "Invalid quantity. Enter a positive number.";
        }
        Stock stock = marketStocks.stream().filter(s -> s.getSymbol().equals(symbol)).findFirst().orElse(null);
        if (stock == null) {
            return "Stock symbol not found.";
        }
        if ("buy".equalsIgnoreCase(action)) {
            double totalCost = stock.getPrice() * quantity;
            if (totalCost > cash) {
                return "Insufficient cash to complete this purchase.";
            }
            cash -= totalCost;
            holdings.compute(symbol, (sym, holding) -> {
                if (holding == null) {
                    return new Holding(symbol, quantity, stock.getPrice());
                }
                int newShares = holding.getShares() + quantity;
                double newAvg = ((holding.getAveragePrice() * holding.getShares()) + (stock.getPrice() * quantity)) / newShares;
                return new Holding(symbol, newShares, newAvg);
            });
            trades.add(new Trade(symbol, "Buy", quantity, stock.getPrice()));
            return "Bought " + quantity + " shares of " + symbol + " for $" + String.format("%.2f", totalCost) + ".";
        }
        if ("sell".equalsIgnoreCase(action)) {
            Holding holding = holdings.get(symbol);
            if (holding == null || holding.getShares() < quantity) {
                return "Insufficient shares to sell.";
            }
            double totalProceeds = stock.getPrice() * quantity;
            cash += totalProceeds;
            int remaining = holding.getShares() - quantity;
            if (remaining > 0) {
                holdings.put(symbol, new Holding(symbol, remaining, holding.getAveragePrice()));
            } else {
                holdings.remove(symbol);
            }
            trades.add(new Trade(symbol, "Sell", quantity, stock.getPrice()));
            return "Sold " + quantity + " shares of " + symbol + " for $" + String.format("%.2f", totalProceeds) + ".";
        }
        return "Unknown trade action.";
    }
}
