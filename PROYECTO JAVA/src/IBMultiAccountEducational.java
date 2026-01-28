import com.ib.client.*;
import com.ib.client.protobuf.ErrorMessageProto.ErrorMessage;
import com.ib.client.protobuf.ExecutionDetailsEndProto.ExecutionDetailsEnd;
import com.ib.client.protobuf.ExecutionDetailsProto.ExecutionDetails;
import com.ib.client.protobuf.OpenOrderProto.OpenOrder;
import com.ib.client.protobuf.OpenOrdersEndProto.OpenOrdersEnd;
import com.ib.client.protobuf.OrderStatusProto.OrderStatus;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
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
    // ⭐ MÉTODO PARA ENVIAR ÓRDENES CON STOP LOSS
    // ============================
    public void sendRealOrdersToMultipleAccounts(List<String> accounts) {

        if (nextOrderId.get() < 0) {
            System.out.println("Aún no se recibió nextValidId; espera conexión.");
            return;
        }

        // ============================
        // ⭐ CONFIGURAR CONTRATO (CAMBIA AQUÍ)
        // ============================
        Contract contract = buildStockContract("AAPL", "STK", "SMART", "USD");

        for (String acc : accounts) {

            // ============================
            // ⭐ ORDEN PRINCIPAL (ENTRADA)
            // ============================
            int orderId = nextOrderId.getAndIncrement();
            Order order = buildLimitOrder("BUY", 2, 258.27, acc);
                                        // ↑    ↑    ↑
                                        // |    |    └── PRECIO ENTRADA (cambias aquí)
                                        // |    └─────── CANTIDAD (cambias aquí)
                                        // └──────────── BUY o SELL
            
            order.orderId(orderId);
            order.transmit(false);  // No enviar todavía
            client.placeOrder(orderId, contract, order);

            // ============================
            // ⭐ STOP LOSS (DEFINE AQUÍ)
            // ============================
            int stopOrderId = nextOrderId.getAndIncrement();
            Order stopLoss = new Order();
            stopLoss.action("SELL");              // Inverso de la orden principal
            stopLoss.orderType("STP");            // Tipo STOP
            stopLoss.auxPrice(255.00);            // ← PRECIO STOP LOSS (CAMBIAS AQUÍ)
            stopLoss.totalQuantity(Decimal.get(2));
            stopLoss.account(acc);
            stopLoss.parentId(orderId);           // Vinculada a orden principal
            stopLoss.transmit(false);             // Todavía no enviar
            client.placeOrder(stopOrderId, contract, stopLoss);

            // ============================
            // ⭐ TAKE PROFIT (OPCIONAL - DEFINE AQUÍ)
            // ============================
            int profitOrderId = nextOrderId.getAndIncrement();
            Order takeProfit = new Order();
            takeProfit.action("SELL");
            takeProfit.orderType("LMT");
            takeProfit.lmtPrice(265.00);          // ← PRECIO TAKE PROFIT (CAMBIAS AQUÍ)
            takeProfit.totalQuantity(Decimal.get(2));
            takeProfit.account(acc);
            takeProfit.parentId(orderId);
            takeProfit.transmit(true);            // AHORA SÍ enviar todas
            client.placeOrder(profitOrderId, contract, takeProfit);

            System.out.println("\n═══════════════════════════════════════");
            System.out.println("  BRACKET ORDER ENVIADA");
            System.out.println("═══════════════════════════════════════");
            System.out.println("Cuenta: " + acc);
            System.out.println("Orden Principal ID: " + orderId);
            System.out.println("Stop Loss ID: " + stopOrderId);
            System.out.println("Take Profit ID: " + profitOrderId);
            System.out.println("───────────────────────────────────────");
            System.out.println("📊 ENTRADA:      $258.27");
            System.out.println("🛑 STOP LOSS:    $255.00 (Pérdida máx: $6.54)");
            System.out.println("🎯 TAKE PROFIT:  $265.00 (Ganancia: $13.46)");
            System.out.println("═══════════════════════════════════════");
        }
    }

    // ============================
    // CONTRATO DE ACCIONES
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
    // ORDEN LÍMITE
    // ============================
    public Order buildLimitOrder(String action, int quantity, double price, String account) {
        Order order = new Order();
        order.action(action);
        order.orderType("LMT");
        order.totalQuantity(Decimal.get(quantity));
        order.lmtPrice(price);
        order.account(account);
        return order;
    }

    // ============================
    // MAIN PRINCIPAL
    // ============================
    public static void main(String[] args) throws InterruptedException {

        IBMultiAccountEducational app = new IBMultiAccountEducational();

        // ============================
        // PUERTO PAPER TRADING (7497) o REAL (7496)
        // ============================
        app.connect("127.0.0.1", 7497, 0);

        Thread.sleep(2000);

        // Tu cuenta
        List<String> cuentas = Arrays.asList("U23331645");

        // Envío de órdenes con stop loss
        app.sendRealOrdersToMultipleAccounts(cuentas);

        Thread.sleep(5000);

        app.disconnect();
    }

    // ============================
    // MÉTODOS EWRAPPER
    // ============================

    @Override 
    public void error(Exception e) { 
        e.printStackTrace(); 
    }
    
    @Override 
    public void error(String str) { 
        System.out.println("Error: " + str); 
    }
    
    @Override 
    public void connectionClosed() { 
        System.out.println("Conexión cerrada."); 
    }

    @Override 
    public void tickSize(int tickerId, int field, Decimal size) {}
    
    @Override 
    public void orderStatus(int orderId, String status, Decimal filled, Decimal remaining, 
                           double avgFillPrice, long permId, int parentId, double lastFillPrice, 
                           int clientId, String whyHeld, double mktCapPrice) {}
    
    @Override 
    public void position(String account, Contract contract, Decimal pos, double avgCost) {}
    
    @Override 
    public void updatePortfolio(Contract contract, Decimal position, double marketPrice, 
                               double marketValue, double averageCost, double unrealizedPNL, 
                               double realizedPNL, String accountName) {}
    
    @Override 
    public void updateMktDepth(int tickerId, int position, int operation, int side, 
                              double price, Decimal size) {}
    
    @Override 
    public void updateMktDepthL2(int tickerId, int position, String marketMaker, int operation, 
                                int side, double price, Decimal size, boolean isSmartDepth) {}
    
    @Override 
    public void realtimeBar(int reqId, long time, double open, double high, double low, 
                           double close, Decimal volume, Decimal wap, int count) {}
    
    @Override 
    public void pnlSingle(int reqId, Decimal pos, double dailyPnL, double unrealizedPnL, 
                         double realizedPnL, double value) {}
    
    @Override 
    public void positionMulti(int reqId, String account, String modelCode, Contract contract, 
                             Decimal pos, double avgCost) {}
    
    @Override 
    public void tickByTickAllLast(int reqId, int tickType, long time, double price, 
                                 Decimal size, TickAttribLast tickAttribLast, 
                                 String exchange, String specialConditions) {}
    
    @Override 
    public void tickByTickBidAsk(int reqId, long time, double bidPrice, double askPrice, 
                                Decimal bidSize, Decimal askSize, TickAttribBidAsk tickAttribBidAsk) {}

    @Override public void tickPrice(int tickerId, int field, double price, TickAttrib attribs) {}
    @Override public void tickOptionComputation(int tickerId, int field, int tickAttrib, double impliedVol, double delta,
                                                double optPrice, double pvDividend, double gamma, double vega, double theta, double underlyingPrice) {}
    @Override public void tickGeneric(int tickerId, int tickType, double value) {}
    @Override public void tickString(int tickerId, int tickType, String value) {}
    @Override public void tickEFP(int tickerId, int tickType, double basisPoints, String formattedBasisPoints,
                                  double impliedFuture, int holdDays, String futureExpiry, double dividendImpact, double dividendsToExpiry) {}
    @Override public void openOrder(int orderId, Contract contract, Order order, OrderState orderState) {}
    @Override public void openOrderEnd() {}
    @Override public void updateAccountValue(String key, String value, String currency, String accountName) {}
    @Override public void updateAccountTime(String timeStamp) {}
    @Override public void accountDownloadEnd(String accountName) {}
    @Override public void contractDetails(int reqId, ContractDetails contractDetails) {}
    @Override public void contractDetailsEnd(int reqId) {}
    @Override public void execDetails(int reqId, Contract contract, Execution execution) {}
    @Override public void execDetailsEnd(int reqId) {}
    @Override public void updateNewsBulletin(int msgId, int msgType, String newsMessage, String originatingExch) {}
    @Override public void managedAccounts(String accountsList) {}
    @Override public void receiveFA(int faDataType, String xml) {}
    @Override public void historicalData(int reqId, Bar bar) {}
    @Override public void historicalDataEnd(int reqId, String startDateStr, String endDateStr) {}
    @Override public void scannerParameters(String xml) {}
    @Override public void scannerData(int reqId, int rank, ContractDetails contractDetails, String distance,
                                      String benchmark, String projection, String legsStr) {}
    @Override public void scannerDataEnd(int reqId) {}
    @Override public void currentTime(long time) {}
    @Override public void fundamentalData(int reqId, String data) {}
    @Override public void deltaNeutralValidation(int reqId, DeltaNeutralContract deltaNeutralContract) {}
    @Override public void tickSnapshotEnd(int reqId) {}
    @Override public void marketDataType(int reqId, int marketDataType) {}
    @Override public void positionEnd() {}
    @Override public void accountSummary(int reqId, String account, String tag, String value, String currency) {}
    @Override public void accountSummaryEnd(int reqId) {}
    @Override public void accountUpdateMulti(int reqId, String account, String modelCode, String key, String value, String currency) {}
    @Override public void accountUpdateMultiEnd(int reqId) {}
    @Override public void bondContractDetails(int reqId, ContractDetails contractDetails) {}
    @Override public void commissionAndFeesReport(CommissionAndFeesReport commissionAndFeesReport) {}
    @Override public void completedOrder(Contract contract, Order order, OrderState orderState) {}
    @Override public void completedOrdersEnd() {}
    @Override public void connectAck() {}
    @Override public void currentTimeInMillis(long timeInMillis) {}
    @Override public void displayGroupList(int reqId, String groups) {}
    @Override public void displayGroupUpdated(int reqId, String contractInfo) {}
    @Override public void error(int id, long orderId, int errorCode, String errorMsg, String advancedOrderRejectJson) {}
    @Override public void errorProtoBuf(ErrorMessage errorMessage) {}
    @Override public void execDetailsEndProtoBuf(ExecutionDetailsEnd executionDetailsEnd) {}
    @Override public void execDetailsProtoBuf(ExecutionDetails executionDetails) {}
    @Override public void familyCodes(FamilyCode[] familyCodes) {}
    @Override public void headTimestamp(int reqId, String headTimestamp) {}
    @Override public void histogramData(int reqId, List<HistogramEntry> items) {}
    @Override public void historicalDataUpdate(int reqId, Bar bar) {}
    @Override public void historicalNews(int reqId, String time, String providerCode, String articleId, String headline) {}
    @Override public void historicalNewsEnd(int reqId, boolean hasMore) {}
    @Override public void historicalSchedule(int reqId, String startDateTime, String endDateTime, String timeZone, List<HistoricalSession> sessions) {}
    @Override public void historicalTicks(int reqId, List<HistoricalTick> ticks, boolean done) {}
    @Override public void historicalTicksBidAsk(int reqId, List<HistoricalTickBidAsk> ticks, boolean done) {}
    @Override public void historicalTicksLast(int reqId, List<HistoricalTickLast> ticks, boolean done) {}
    @Override public void marketRule(int marketRuleId, PriceIncrement[] priceIncrements) {}
    @Override public void mktDepthExchanges(DepthMktDataDescription[] depthMktDataDescriptions) {}
    @Override public void newsArticle(int requestId, int articleType, String articleText) {}
    @Override public void newsProviders(NewsProvider[] newsProviders) {}
    @Override public void openOrderProtoBuf(OpenOrder openOrder) {}
    @Override public void openOrdersEndProtoBuf(OpenOrdersEnd openOrdersEnd) {}
    @Override public void orderBound(long orderId, int apiClientId, int apiOrderId) {}
    @Override public void orderStatusProtoBuf(OrderStatus orderStatus) {}
    @Override public void pnl(int reqId, double dailyPnL, double unrealizedPnL, double realizedPnL) {}
    @Override public void positionMultiEnd(int reqId) {}
    @Override public void replaceFAEnd(int reqId, String text) {}
    @Override public void rerouteMktDataReq(int reqId, int conid, String exchange) {}
    @Override public void rerouteMktDepthReq(int reqId, int conid, String exchange) {}
    @Override public void securityDefinitionOptionalParameter(int reqId, String exchange, int underlyingConId, String tradingClass,
                                                              String multiplier, Set<String> expirations, Set<Double> strikes) {}
    @Override public void securityDefinitionOptionalParameterEnd(int reqId) {}
    @Override public void smartComponents(int reqId, Map<Integer, Entry<String, Character>> theMap) {}
    @Override public void softDollarTiers(int reqId, SoftDollarTier[] tiers) {}
    @Override public void symbolSamples(int reqId, ContractDescription[] contractDescriptions) {}
    @Override public void tickByTickMidPoint(int reqId, long time, double midPoint) {}
    @Override public void tickNews(int tickerId, long timeStamp, String providerCode, String articleId, String headline, String extraData) {}
    @Override public void tickReqParams(int tickerId, double minTick, String bboExchange, int snapshotPermissions) {}
    @Override public void userInfo(int reqId, String whiteBrandingId) {}
    @Override public void verifyAndAuthCompleted(boolean isSuccessful, String errorText) {}
    @Override public void verifyAndAuthMessageAPI(String apiData, String xyzChallenge) {}
    @Override public void verifyCompleted(boolean isSuccessful, String errorText) {}
    @Override public void verifyMessageAPI(String apiData) {}
    @Override public void wshEventData(int reqId, String dataJson) {}
    @Override public void wshMetaData(int reqId, String dataJson) {}
}
