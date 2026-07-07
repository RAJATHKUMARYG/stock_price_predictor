import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    private static final String USERNAME = "trader";
    private static final String PASSWORD = "trade123";
    private static final int START_PORT = 8000;

    public static void main(String[] args) throws IOException {
        TradingPlatform platform = new TradingPlatform();
        HttpServer server = null;
        int port = START_PORT;

        for (int i = 0; i < 6; i++) {
            try {
                server = HttpServer.create(new InetSocketAddress(port), 0);
                break;
            } catch (IOException ignored) {
                port++;
            }
        }

        if (server == null) {
            System.err.println("Unable to bind the server to any port starting at " + START_PORT);
            return;
        }

        int finalPort = port;
        server.createContext("/", exchange -> {
            try {
                route(exchange, platform);
            } finally {
                exchange.close();
            }
        });
        server.setExecutor(null);
        server.start();

        System.out.println("Stock trading website started at http://localhost:" + finalPort + "/");
        System.out.println("Login with trader / trade123");
    }

    private static void route(HttpExchange exchange, TradingPlatform platform) throws IOException {
        String path = exchange.getRequestURI().getPath();

        switch (path) {
            case "/":
                redirect(exchange, isLoggedIn(exchange) ? "/dashboard" : "/login");
                break;
            case "/login":
                handleLogin(exchange);
                break;
            case "/logout":
                handleLogout(exchange);
                break;
            case "/dashboard":
                requireLogin(exchange, () -> handleDashboard(exchange, platform));
                break;
            case "/market":
                requireLogin(exchange, () -> handleMarket(exchange, platform));
                break;
            case "/portfolio":
                requireLogin(exchange, () -> handlePortfolio(exchange, platform));
                break;
            case "/trade":
                requireLogin(exchange, () -> handleTrade(exchange, platform));
                break;
            case "/history":
                requireLogin(exchange, () -> handleHistory(exchange, platform));
                break;
            default:
                sendHtml(exchange, 404, page("Not Found", "<p>Page not found.</p><p><a href=\"/dashboard\">Back to dashboard</a></p>"));
                break;
        }
    }

    @FunctionalInterface
    private interface ExchangeHandler {
        void handle() throws IOException;
    }

    private static void requireLogin(HttpExchange exchange, ExchangeHandler handler) throws IOException {
        if (!isLoggedIn(exchange)) {
            redirect(exchange, "/login");
            return;
        }
        handler.handle();
    }

    private static void handleLogin(HttpExchange exchange) throws IOException {
        if (exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            Map<String, String> form = parseForm(exchange);
            String username = form.getOrDefault("username", "");
            String password = form.getOrDefault("password", "");
            if (USERNAME.equals(username) && PASSWORD.equals(password)) {
                exchange.getResponseHeaders().add("Set-Cookie", "loggedin=true; Path=/");
                redirect(exchange, "/dashboard");
                return;
            }
            sendHtml(exchange, 200, page("Login", loginForm("Invalid login credentials.")));
            return;
        }
        sendHtml(exchange, 200, page("Login", loginForm(null)));
    }

    private static void handleLogout(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Set-Cookie", "loggedin=false; Path=/; Max-Age=0");
        redirect(exchange, "/login");
    }

    private static void handleDashboard(HttpExchange exchange, TradingPlatform platform) throws IOException {
        StringBuilder content = new StringBuilder();
        content.append(header("Trading Dashboard", "Track your portfolio, market data, and recent activity."));
        content.append(statSection(platform));
        content.append(featureCards());
        sendHtml(exchange, 200, page("Dashboard", content.toString()));
    }

    private static void handleMarket(HttpExchange exchange, TradingPlatform platform) throws IOException {
        StringBuilder content = new StringBuilder();
        content.append(header("Market Data", "Live stock quotes and buy options."));
        content.append(marketTable(platform));
        sendHtml(exchange, 200, page("Market", content.toString()));
    }

    private static void handlePortfolio(HttpExchange exchange, TradingPlatform platform) throws IOException {
        StringBuilder content = new StringBuilder();
        content.append(header("Portfolio", "Your holdings and account value."));
        content.append(portfolioTable(platform));
        sendHtml(exchange, 200, page("Portfolio", content.toString()));
    }

    private static void handleTrade(HttpExchange exchange, TradingPlatform platform) throws IOException {
        if (exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            Map<String, String> form = parseForm(exchange);
            String action = form.getOrDefault("action", "buy");
            String symbol = form.getOrDefault("symbol", "");
            int quantity;
            try {
                quantity = Integer.parseInt(form.getOrDefault("quantity", "0"));
            } catch (NumberFormatException e) {
                quantity = 0;
            }
            String message = platform.executeTrade(action, symbol, quantity);
            sendHtml(exchange, 200, page("Trade Result", "<p>" + escapeHtml(message) + "</p><p><a href=\"/portfolio\">View Portfolio</a></p>"));
            return;
        }
        sendHtml(exchange, 200, page("Trade", tradeForm(platform)));
    }

    private static void handleHistory(HttpExchange exchange, TradingPlatform platform) throws IOException {
        StringBuilder content = new StringBuilder();
        content.append(header("Trade History", "All executed transactions."));
        content.append(historyTable(platform));
        sendHtml(exchange, 200, page("History", content.toString()));
    }

    private static String page(String title, String body) {
        return "<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>" + escapeHtml(title) + "</title>" +
                "<style>body{margin:0;font-family:'Times New Roman',serif;background:#e9f2ff;color:#102147;}" +
                "header{background:#1f4d92;color:#fff;padding:24px 32px;box-shadow:0 20px 60px rgba(0,0,0,0.08);}header h1{margin:0;font-size:2.2rem;}" +
                "nav{display:flex;justify-content:space-between;align-items:center;max-width:1120px;margin:0 auto;padding:18px 0;}nav a{color:#fff;margin-left:18px;text-decoration:none;font-weight:700;}" +
                "main{max-width:1120px;margin:28px auto;padding:0 24px;} .card{background:#fff;border-radius:20px;box-shadow:0 18px 50px rgba(15,55,110,0.1);padding:26px;margin-bottom:24px;}" +
                "button{background:#1f4d92;color:#fff;border:none;border-radius:12px;padding:12px 20px;cursor:pointer;font-weight:700;} input,select{width:100%;padding:12px 14px;border-radius:12px;border:1px solid #b3c6e8;margin-top:8px;margin-bottom:18px;}" +
                "table{width:100%;border-collapse:collapse;margin-top:18px;} th,td{padding:16px;border-bottom:1px solid #dbe5f8;text-align:left;} th{background:#f1f6ff;} .topbar{display:flex;gap:18px;flex-wrap:wrap;} .card-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:20px;margin-top:20px;} .card-grid .card{padding:22px;} .positive{color:#117a33;} .negative{color:#b22418;} .footer{margin-top:26px;text-align:center;color:#60708d;}</style></head><body>" +
                "<header><nav><div><h1>TradeSim</h1></div><div class=\"topbar\"><a href=\"/dashboard\">Dashboard</a><a href=\"/market\">Market</a><a href=\"/portfolio\">Portfolio</a><a href=\"/history\">History</a><a href=\"/logout\">Logout</a></div></nav></header><main>" + body + "</main><div class=\"footer\">Simulated trading platform built with Java and simple HTTP UI.</div></body></html>";
    }

    private static String header(String title, String subtitle) {
        return "<div class=\"card\"><h2>" + escapeHtml(title) + "</h2><p>" + escapeHtml(subtitle) + "</p></div>";
    }

    private static String statSection(TradingPlatform platform) {
        return "<div class=\"card-grid\">" +
                statCard("Cash Balance", "$" + String.format("%.2f", platform.getCash())) +
                statCard("Portfolio Value", "$" + String.format("%.2f", platform.getPortfolioValue())) +
                statCard("Positions", String.valueOf(platform.getHoldingsCount())) +
                statCard("Transactions", String.valueOf(platform.getTrades().size())) +
                "</div>";
    }

    private static String statCard(String label, String value) {
        return "<div class=\"card\"><h3>" + escapeHtml(label) + "</h3><p style=\"font-size:1.8rem;font-weight:700;margin:14px 0 0;\">" + escapeHtml(value) + "</p></div>";
    }

    private static String featureCards() {
        return "<div class=\"card-grid\">" +
                "<div class=\"card\"><h3>Market Snapshot</h3><p>Quick access to available stock quotes and price movements.</p></div>" +
                "<div class=\"card\"><h3>Portfolio Overview</h3><p>Review your current holdings and account strength at a glance.</p></div>" +
                "<div class=\"card\"><h3>Buy / Sell</h3><p>Execute trades with a fast, simple transaction form.</p></div>" +
                "</div>";
    }

    private static String marketTable(TradingPlatform platform) {
        StringBuilder builder = new StringBuilder();
        builder.append("<div class=\"card\"><table><thead><tr><th>Symbol</th><th>Name</th><th>Price</th><th>Change</th><th>Action</th></tr></thead><tbody>");
        for (Stock stock : platform.getMarketStocks()) {
            builder.append("<tr>");
            builder.append("<td>" + stock.getSymbol() + "</td>");
            builder.append("<td>" + escapeHtml(stock.getName()) + "</td>");
            builder.append("<td>$" + String.format("%.2f", stock.getPrice()) + "</td>");
            builder.append("<td class=\"" + (stock.getDailyChange() >= 0 ? "positive" : "negative") + "\">" + String.format("%+.2f%%", stock.getDailyChange()) + "</td>");
            builder.append("<td><a class=\"button-outline\" href=\"/trade?symbol=" + stock.getSymbol() + "\">Trade</a></td>");
            builder.append("</tr>");
        }
        builder.append("</tbody></table></div>");
        return builder.toString();
    }

    private static String portfolioTable(TradingPlatform platform) {
        StringBuilder builder = new StringBuilder();
        builder.append("<div class=\"card\"><table><thead><tr><th>Symbol</th><th>Shares</th><th>Average Price</th><th>Value</th></tr></thead><tbody>");
        for (Holding holding : platform.getHoldings()) {
            builder.append("<tr>");
            builder.append("<td>" + holding.getSymbol() + "</td>");
            builder.append("<td>" + holding.getShares() + "</td>");
            builder.append("<td>$" + String.format("%.2f", holding.getAveragePrice()) + "</td>");
            builder.append("<td>$" + String.format("%.2f", holding.getValue()) + "</td>");
            builder.append("</tr>");
        }
        builder.append("</tbody></table></div>");
        return builder.toString();
    }

    private static String tradeForm(TradingPlatform platform) {
        StringBuilder builder = new StringBuilder();
        builder.append("<div class=\"card\"><form method=\"post\" action=\"/trade\">" +
                "<label>Action</label><select name=\"action\"><option value=\"buy\">Buy</option><option value=\"sell\">Sell</option></select>" +
                "<label>Symbol</label><select name=\"symbol\">" );
        for (Stock stock : platform.getMarketStocks()) {
            builder.append("<option value=\"" + stock.getSymbol() + "\">" + stock.getSymbol() + " - " + escapeHtml(stock.getName()) + "</option>");
        }
        builder.append("</select><label>Quantity</label><input type=\"number\" name=\"quantity\" min=\"1\" value=\"1\">" +
                "<button type=\"submit\">Execute Trade</button></form></div>");
        return builder.toString();
    }

    private static String historyTable(TradingPlatform platform) {
        StringBuilder builder = new StringBuilder();
        builder.append("<div class=\"card\"><table><thead><tr><th>Date</th><th>Symbol</th><th>Action</th><th>Shares</th><th>Price</th></tr></thead><tbody>");
        for (Trade trade : platform.getTrades()) {
            builder.append("<tr>");
            builder.append("<td>" + escapeHtml(trade.getDateTime()) + "</td>");
            builder.append("<td>" + trade.getSymbol() + "</td>");
            builder.append("<td>" + trade.getAction() + "</td>");
            builder.append("<td>" + trade.getQuantity() + "</td>");
            builder.append("<td>$" + String.format("%.2f", trade.getPrice()) + "</td>");
            builder.append("</tr>");
        }
        builder.append("</tbody></table></div>");
        return builder.toString();
    }

    private static String loginForm(String error) {
        return "<div class=\"card\">" +
                (error == null ? "" : "<div class=\"alert\">" + escapeHtml(error) + "</div>") +
                "<form method=\"post\" action=\"/login\">" +
                "<label>Username</label><input name=\"username\" required>" +
                "<label>Password</label><input type=\"password\" name=\"password\" required>" +
                "<button type=\"submit\">Login</button></form></div>";
    }

    private static boolean isLoggedIn(HttpExchange exchange) {
        List<String> cookies = exchange.getRequestHeaders().get("Cookie");
        if (cookies == null) return false;
        for (String header : cookies) {
            for (String cookie : header.split(";")) {
                String[] parts = cookie.trim().split("=", 2);
                if (parts.length == 2 && "loggedin".equals(parts[0]) && "true".equals(parts[1])) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Map<String, String> parseForm(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parseQuery(body);
    }

    private static Map<String, String> parseQuery(String query) throws IOException {
        Map<String, String> result = new HashMap<>();
        if (query == null || query.isEmpty()) return result;
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) {
                result.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8), URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
            }
        }
        return result;
    }

    private static void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
    }

    private static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
