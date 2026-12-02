package com.dsc5003.fooddelivery.concurrency;

import com.dsc5003.fooddelivery.auth.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Section 11.2 correctness matrix. Disabled by default; run with:
 *   mvnw.cmd test -Dconcurrency.tests=true
 *
 * It uses the real MySQL database and self-cleans every stress_test_ user.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.experiments.enabled=true",
                "app.orders.auto-cancel-enabled=false",
                "app.checkout.strategy=atomic",
                "app.checkout.isolation=DEFAULT"
        })
@EnabledIfSystemProperty(named = "concurrency.tests", matches = "true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ConcurrencyCorrectnessTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private final HttpClient http = HttpClient.newHttpClient();
    private final String runId = Long.toString(System.nanoTime(), 36);
    private final int phoneSeed = ThreadLocalRandom.current().nextInt(1000000);

    private int originalStock1;
    private int originalStock2;
    private int originalStatus1;
    private String adminToken;

    @BeforeAll
    void captureBaseline() {
        originalStock1 = stock(1);
        originalStock2 = stock(2);
        originalStatus1 = jdbc.queryForObject("SELECT status FROM dish WHERE id = 1", Integer.class);
        adminToken = jwtService.createToken(1L, "ADMIN", "admin");
        cleanup();
    }

    @AfterAll
    void restoreBaseline() {
        cleanup();
        jdbc.update("UPDATE dish SET stock = ?, status = ? WHERE id = 1", originalStock1, originalStatus1);
        jdbc.update("UPDATE dish SET stock = ? WHERE id = 2", originalStock2);
    }

    @Test
    void singleItemOversell() throws Exception {
        for (String strategy : List.of("atomic", "pessimistic")) {
            for (String isolation : List.of("REPEATABLE_READ", "READ_COMMITTED")) {
                cleanup();
                resetStock(1, 10);
                List<TestUser> users = new ArrayList<>();
                for (int i = 0; i < 30; i += 1) {
                    users.add(createUser(i, Map.of(1L, 1)));
                }
                List<HttpResult> results = runConcurrent(users.stream()
                        .map(user -> (Callable<HttpResult>) () -> checkout(user,
                                UUID.randomUUID().toString(), strategy, isolation))
                        .toList());
                long success = results.stream().filter(result -> result.code() == 0).count();
                String label = strategy + "/" + isolation;
                assertEquals(10L, success, label + " success");
                assertEquals(0, stock(1), label + " final stock");
                assertEquals(10L, orderCount(), label + " persisted orders");
                assertTrue(results.stream().allMatch(result -> result.code() == 0 || result.code() == 42201),
                        label + " codes=" + codes(results));
            }
        }
        cleanup();
    }

    @Test
    void quantityGreaterThanOne() throws Exception {
        for (String isolation : List.of("REPEATABLE_READ", "READ_COMMITTED")) {
            cleanup();
            resetStock(1, 30);
            List<TestUser> users = new ArrayList<>();
            for (int i = 0; i < 10; i += 1) {
                users.add(createUser(i, Map.of(1L, 3)));
            }
            List<HttpResult> results = runConcurrent(users.stream()
                    .map(user -> (Callable<HttpResult>) () -> checkout(user,
                            UUID.randomUUID().toString(), "atomic", isolation))
                    .toList());
            assertEquals(10L, results.stream().filter(result -> result.code() == 0).count(),
                    isolation + " success");
            assertEquals(0, stock(1), isolation + " final stock");
            assertEquals(30L, detailQuantity(), isolation + " sold quantity");
        }
        cleanup();
    }

    @Test
    void multiItemPartialShortageRollsBack() throws Exception {
        for (String isolation : List.of("REPEATABLE_READ", "READ_COMMITTED")) {
            cleanup();
            resetStock(1, 5);
            resetStock(2, 0);
            TestUser user = createUser(0, Map.of(1L, 1, 2L, 1));
            HttpResult result = checkout(user, UUID.randomUUID().toString(), "atomic", isolation);
            assertEquals(42201, result.code(), isolation + " insufficient stock");
            assertEquals(5, stock(1), isolation + " first item rolled back");
            assertEquals(2, cartCount(user.userId), isolation + " cart retained");
            assertEquals(0L, orderCount(), isolation + " no order persisted");
        }
        cleanup();
    }

    @Test
    void duplicateSubmitCreatesOneOrder() throws Exception {
        for (String isolation : List.of("REPEATABLE_READ", "READ_COMMITTED")) {
            cleanup();
            resetStock(1, 5);
            TestUser user = createUser(0, Map.of(1L, 1));
            String key = UUID.randomUUID().toString();
            List<HttpResult> results = runConcurrent(List.of(
                    () -> checkout(user, key, "atomic", isolation),
                    () -> checkout(user, key, "atomic", isolation)
            ));
            assertTrue(results.stream().allMatch(result -> result.code() == 0),
                    isolation + " codes=" + codes(results));
            assertEquals(1L, orderCount(), isolation + " one order");
            assertEquals(4, stock(1), isolation + " one deduction");
            assertEquals(results.get(0).orderId(), results.get(1).orderId(),
                    isolation + " same order id");
        }
        cleanup();
    }

    @Test
    void offSaleItemRejectedWithoutStockChange() throws Exception {
        cleanup();
        resetStock(1, 5);
        TestUser user = createUser(0, Map.of(1L, 1));
        jdbc.update("UPDATE dish SET status = 0 WHERE id = 1");
        try {
            HttpResult result = checkout(user, UUID.randomUUID().toString(), "atomic", "REPEATABLE_READ");
            assertEquals(42202, result.code());
            assertEquals(5, stock(1));
            assertEquals(1, cartCount(user.userId));
            assertEquals(0L, orderCount());
        } finally {
            jdbc.update("UPDATE dish SET status = 1 WHERE id = 1");
            cleanup();
        }
    }

    @Test
    void statusRaceOnlyOneAccepts() throws Exception {
        cleanup();
        resetStock(1, 5);
        TestUser user = createUser(0, Map.of(1L, 1));
        HttpResult checkout = checkout(user, UUID.randomUUID().toString(), "atomic", "REPEATABLE_READ");
        assertEquals(0, checkout.code());
        assertEquals(0, pay(user.token, checkout.orderId()).code());
        List<HttpResult> results = runConcurrent(List.of(
                () -> accept(checkout.orderId()),
                () -> accept(checkout.orderId())
        ));
        assertEquals(1L, results.stream().filter(result -> result.code() == 0).count());
        assertEquals(1L, results.stream().filter(result -> result.code() == 40900).count());
        assertEquals(3, orderStatus(checkout.orderId()));
        cleanup();
    }

    @Test
    void cancelRestoresStockOnce() throws Exception {
        for (String isolation : List.of("REPEATABLE_READ", "READ_COMMITTED")) {
            cleanup();
            resetStock(1, 5);
            TestUser user = createUser(0, Map.of(1L, 1));
            HttpResult checkout = checkout(user, UUID.randomUUID().toString(), "atomic", isolation);
            assertEquals(0, checkout.code(), isolation + " checkout");
            assertEquals(0, pay(user.token, checkout.orderId()).code(), isolation + " pay");
            assertEquals(4, stock(1), isolation + " after pay");
            assertEquals(0, cancel(user.token, checkout.orderId()).code(), isolation + " first cancel");
            assertEquals(5, stock(1), isolation + " restored once");
            assertEquals(0, cancel(user.token, checkout.orderId()).code(), isolation + " second cancel");
            assertEquals(5, stock(1), isolation + " not restored twice");
            assertEquals(6, orderStatus(checkout.orderId()), isolation + " cancelled");
        }
        cleanup();
    }

    @Test
    void multiItemDeadlockPressure() throws Exception {
        for (String strategy : List.of("atomic", "pessimistic")) {
            for (String isolation : List.of("REPEATABLE_READ", "READ_COMMITTED")) {
                cleanup();
                resetStock(1, 50);
                resetStock(2, 50);
                List<TestUser> users = new ArrayList<>();
                for (int i = 0; i < 10; i += 1) {
                    users.add(createUser(i, Map.of(1L, 1, 2L, 1)));
                }
                List<HttpResult> results = runConcurrent(users.stream()
                        .map(user -> (Callable<HttpResult>) () -> checkout(user,
                                UUID.randomUUID().toString(), strategy, isolation))
                        .toList());
                String label = strategy + "/" + isolation;
                assertTrue(results.stream().allMatch(result -> result.code() == 0),
                        label + " codes=" + codes(results));
                assertEquals(40, stock(1), label + " dish1");
                assertEquals(40, stock(2), label + " dish2");
                assertEquals(10L, orderCount(), label + " orders");
                assertEquals(20L, detailQuantity(), label + " detail quantity");
            }
        }
        cleanup();
    }

    private List<HttpResult> runConcurrent(List<Callable<HttpResult>> tasks) throws Exception {
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<HttpResult>> futures = new ArrayList<>();
            for (Callable<HttpResult> task : tasks) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await(30, TimeUnit.SECONDS);
                    return task.call();
                }));
            }
            assertTrue(ready.await(30, TimeUnit.SECONDS));
            start.countDown();
            List<HttpResult> results = new ArrayList<>();
            for (Future<HttpResult> future : futures) {
                results.add(future.get(120, TimeUnit.SECONDS));
            }
            return results;
        }
    }

    private TestUser createUser(int sequence, Map<Long, Integer> items) {
        String openid = "stress_test_" + runId + "_" + sequence;
        String phone = String.format("137%08d", (phoneSeed + sequence) % 100000000);
        long userId = insertUser(openid, "Stress Test " + sequence, phone);
        long addressId = insertAddress(userId, phone);
        for (Map.Entry<Long, Integer> entry : items.entrySet()) {
            insertCart(userId, entry.getKey(), entry.getValue());
        }
        String token = jwtService.createToken(userId, "USER", null);
        return new TestUser(userId, addressId, token);
    }

    private long insertUser(String openid, String name, String phone) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO `user` (openid, name, phone) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, openid);
            statement.setString(2, name);
            statement.setString(3, phone);
            return statement;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    private long insertAddress(long userId, String phone) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO address_book (user_id, consignee, sex, phone, detail, label, is_default) "
                            + "VALUES (?, 'Stress Test', 1, ?, 'Stress test address', 'Test', 1)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, userId);
            statement.setString(2, phone);
            return statement;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    private void insertCart(long userId, long dishId, int quantity) {
        Map<String, Object> dish = jdbc.queryForMap(
                "SELECT name, image, price FROM dish WHERE id = ?", dishId);
        jdbc.update("INSERT INTO shopping_cart (name, image, user_id, dish_id, setmeal_id, dish_flavor, number, amount) "
                        + "VALUES (?, ?, ?, ?, NULL, NULL, ?, ?)",
                dish.get("name"), dish.get("image"), userId, dishId, quantity, dish.get("price"));
    }

    private HttpResult checkout(TestUser user, String key, String strategy, String isolation) {
        return post("/api/user/checkout", user.token,
                Map.of("Idempotency-Key", key,
                        "X-Stock-Strategy", strategy,
                        "X-Isolation-Level", isolation),
                "{}");
    }

    private HttpResult pay(String userToken, long orderId) {
        return post("/api/user/orders/" + orderId + "/pay", userToken, Map.of(), null);
    }

    private HttpResult cancel(String userToken, long orderId) {
        return post("/api/user/orders/" + orderId + "/cancel", userToken, Map.of(),
                "{\"reason\":\"correctness test\"}");
    }

    private HttpResult accept(long orderId) {
        return post("/api/admin/orders/" + orderId + "/accept", adminToken, Map.of(), null);
    }

    private HttpResult post(String path, String token, Map<String, String> headers, String body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(
                            URI.create("http://127.0.0.1:" + port + path))
                    .timeout(java.time.Duration.ofSeconds(60))
                    .header("Authorization", "Bearer " + token);
            headers.forEach(builder::header);
            if (body != null) {
                builder.header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body));
            } else {
                builder.POST(HttpRequest.BodyPublishers.noBody());
            }
            HttpResponse<String> response = http.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString());
            JsonNode json = response.body().isEmpty() ? null : objectMapper.readTree(response.body());
            int code = json == null ? -1 : json.path("code").asInt(-1);
            long orderId = json == null ? 0 : json.path("data").path("orderId").asLong(0);
            return new HttpResult(response.statusCode(), code, orderId, response.body());
        } catch (Exception ex) {
            throw new IllegalStateException("HTTP call failed: " + path, ex);
        }
    }

    private int stock(long dishId) {
        Integer value = jdbc.queryForObject("SELECT stock FROM dish WHERE id = ?", Integer.class, dishId);
        return value == null ? 0 : value;
    }

    private void resetStock(long dishId, int stock) {
        jdbc.update("UPDATE dish SET stock = ? WHERE id = ?", stock, dishId);
    }

    private int cartCount(long userId) {
        Integer value = jdbc.queryForObject(
                "SELECT COUNT(*) FROM shopping_cart WHERE user_id = ?", Integer.class, userId);
        return value == null ? 0 : value;
    }

    private long orderCount() {
        Long value = jdbc.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE user_id IN "
                        + "(SELECT id FROM `user` WHERE openid LIKE 'stress_test_%')", Long.class);
        return value == null ? 0 : value;
    }

    private long detailQuantity() {
        Long value = jdbc.queryForObject(
                "SELECT COALESCE(SUM(od.number), 0) FROM order_detail od "
                        + "INNER JOIN orders o ON od.order_id = o.id "
                        + "WHERE o.user_id IN (SELECT id FROM `user` WHERE openid LIKE 'stress_test_%')",
                Long.class);
        return value == null ? 0 : value;
    }

    private int orderStatus(long orderId) {
        Integer value = jdbc.queryForObject(
                "SELECT status FROM orders WHERE id = ?", Integer.class, orderId);
        return value == null ? 0 : value;
    }

    private String codes(List<HttpResult> results) {
        return results.stream().map(result -> String.valueOf(result.code())).toList().toString();
    }

    private void cleanup() {
        jdbc.update("DELETE FROM orders WHERE user_id IN "
                + "(SELECT id FROM `user` WHERE openid LIKE 'stress_test_%')");
        jdbc.update("DELETE FROM shopping_cart WHERE user_id IN "
                + "(SELECT id FROM `user` WHERE openid LIKE 'stress_test_%')");
        jdbc.update("DELETE FROM address_book WHERE user_id IN "
                + "(SELECT id FROM `user` WHERE openid LIKE 'stress_test_%')");
        jdbc.update("DELETE FROM `user` WHERE openid LIKE 'stress_test_%'");
    }

    private record TestUser(long userId, long addressId, String token) {
    }

    private record HttpResult(int httpStatus, int code, long orderId, String body) {
    }
}
