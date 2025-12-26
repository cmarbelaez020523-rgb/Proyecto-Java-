import com.ib.client.*;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class IBMultiAccountEducational implements EWrapper {

    private final EClientSocket client;
    private final EJavaSignal signal;
    private final AtomicInteger nextOrderId = new AtomicInteger(-1);

    public IBMultiAccountEducational() {
        signal = new EJavaSignal();
        client = new EClientSocket(this, signal);
    }

    // ============================
    // CONEXIÓN
    // ============================
    public void connect(String host, int port, int clientId) {
        client.eConnect(host, port, clientId);

        if (!client.isConnected()) {
            System.out.println("Error al conectar.");
        } else {
            System.out.println("Conectado a IB Gateway/ TWS");
        }
    }

    public void disconnect() {
        client.eDisconnect();
        System.out.println("Desconectado.");
    }

    // ============================
    // RECIBE EL NEXT VALID ORDER ID
    // ============================
    @Override
    public void nextValidId(int orderId) {
        nextOrderId.set(orderId);
        System.out.println("nextValidId recibido: " + orderId);
    }

    // ============================
    // MÉTODO PARA ENVIAR ÓRDENES REALES
    // ============================
    public void sendRealOrdersToMultipleAccounts(List<String> accounts) {

        if (nextOrderId.get() < 0) {
            System.out.println("Aún no se recibió nextValidId; espera conexión.");
            return;
        }

        // Contrato de ejemplo (AAPL)
        Contract contract = buildStockContract("AAPL", "STK", "SMART", "USD");

        for (String acc : accounts) {

            int orderId = nextOrderId.getAndIncrement();

            Order order = buildLimitOrder("BUY", 1, 120.00, acc);

            // ============================
            // ENVÍO REAL DE LA ORDEN
            // ============================
            client.placeOrder(orderId, contract, order);

            System.out.println("\n===== ORDEN REAL ENVIADA =====");
            System.out.println("Cuenta: " + acc);
            System.out.println("OrderId: " + orderId);
        }
    }

    // ============================
    // CONTRATO AAPL EJEMPLO
    // ============================
    public Contract buildStockContract(String symbol, String secType, String exchange, String currency) {
        Contract contract = new Contract();
        contract.symbol(symbol);
        contract.secType(secType);
        contract.exchange(exchange);
        contract.currency(currency);
        return contract;
    }

    // ============================
    // ORDEN LÍMITE EJEMPLO
    // ============================
    public Order buildLimitOrder(String action, int quantity, double price, String account) {
        Order order = new Order();
        order.action(action);
        order.orderType("LMT");
        order.totalQuantity(quantity);
        order.lmtPrice(price);
        order.account(account); // puedes quitarlo si solo operas una cuenta
        return order;
    }

    // ============================
    // MAIN PRINCIPAL
    // ============================
    public static void main(String[] args) throws InterruptedException {

        IBMultiAccountEducational app = new IBMultiAccountEducational();

        // ============================
        // PUERTO REAL (LIVE TRADING)
        // ============================
        app.connect("127.0.0.1", 7497, 0);

        Thread.sleep(2000);

        // Coloca tu cuenta real aquí
        List<String> cuentas = Arrays.asList("DUO907961");

        // Envío de órdenes reales
        app.sendRealOrdersToMultipleAccounts(cuentas);

        Thread.sleep(5000);

        app.disconnect();
    }

    // ============================
    // OTROS MÉTODOS DEL WRAPPER
    // ============================

    @Override public void error(int id, int errorCode, String errorMsg) {
        System.out.println("Error: " + id + " - " + errorCode + " - " + errorMsg);
    }
    @Override public void error(Exception e) { e.printStackTrace(); }
    @Override public void error(String str) { System.out.println("Error: " + str); }
    @Override public void connectionClosed() { System.out.println("Conexión cerrada."); }

    // Implementaciones vacías requeridas:
    @Override public void tickPrice(int tickerId, int field, double price, TickAttrib attribs) {}
    @Override public void tickSize(int tickerId, int field, int size) {}
    @Override public void tickOptionComputation(int tickerId, int field, int tickAttrib, double impliedVol, double delta,
                                                double optPrice, double pvDividend, double gamma, double vega, double theta, double underlyingPrice) {}
    @Override public void tickGeneric(int tickerId, int tickType, double value) {}
    @Override public void tickString(int tickerId, int tickType, String value) {}
    @Override public void tickEFP(int tickerId, int tickType, double basisPoints, String formattedBasisPoints,
                                  double impliedFuture, int holdDays, String futureExpiry, double dividendImpact, double dividendsToExpiry) {}
    @Override public void orderStatus(int orderId, String status, double filled, double remaining,
                                      double avgFillPrice, int permId, int parentId, double lastFillPrice,
                                      int clientId, String whyHeld, double mktCapPrice) {}
    @Override public void openOrder(int orderId, Contract contract, Order order, OrderState orderState) {}
    @Override public void openOrderEnd() {}
    @Override public void updateAccountValue(String key, String value, String currency, String accountName) {}
    @Override public void updatePortfolio(Contract contract, double position, double marketPrice, double marketValue,
                                          double averageCost, double unrealizedPNL, double realizedPNL, String accountName) {}
    @Override public void updateAccountTime(String timeStamp) {}
    @Override public void accountDownloadEnd(String accountName) {}
    @Override public void contractDetails(int reqId, ContractDetails contractDetails) {}
    @Override public void contractDetailsEnd(int reqId) {}
    @Override public void execDetails(int reqId, Contract contract, Execution execution) {}
    @Override public void execDetailsEnd(int reqId) {}
    @Override public void updateMktDepth(int tickerId, int position, int operation, int side, double price, int size) {}
    @Override public void updateMktDepthL2(int tickerId, int position, String marketMaker, int operation, int side, double price, int size, boolean isSmartDepth) {}
    @Override public void updateNewsBulletin(int msgId, int msgType, String newsMessage, String originatingExch) {}
    @Override public void managedAccounts(String accountsList) {}
    @Override public void receiveFA(int faDataType, String xml) {}
    @Override public void historicalData(int reqId, Bar bar) {}
    @Override public void historicalDataEnd(int reqId, String startDateStr, String endDateStr) {}
    @Override public void scannerParameters(String xml) {}
    @Override public void scannerData(int reqId, int rank, ContractDetails contractDetails, String distance,
                                      String benchmark, String projection, String legsStr) {}
    @Override public void scannerDataEnd(int reqId) {}
    @Override public void realtimeBar(int reqId, long time, double open, double high, double low, double close,
                                      long volume, double wap, int count) {}
    @Override public void currentTime(long time) {}
    @Override public void fundamentalData(int reqId, String data) {}
    @Override public void deltaNeutralValidation(int reqId, DeltaNeutralContract deltaNeutralContract) {}
    @Override public void tickSnapshotEnd(int reqId) {}
    @Override public void marketDataType(int reqId, int marketDataType) {}
    @Override public void commissionReport(CommissionReport commissionReport) {}
    @Override public void position(String account, Contract contract, double pos, double avgCost) {}
    @Override public void positionEnd() {}
    @Override public void accountSummary(int reqId, String account, String tag, String value, String currency) {}
    @Override public void accountSummaryEnd(int reqId) {}
}