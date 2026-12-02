package com.dsc5003.fooddelivery.stress;

import com.dsc5003.fooddelivery.auth.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * M1 stress profile. It is a separate process:
 *   1. service process: dev profile + experiments enabled, listening on 8080
 *   2. this process: --spring.profiles.active=stress --app.stress.*
 *
 * Each request uses a different stress_ customer, because the per-customer user row lock
 * would otherwise serialize requests and hide the stock race (section 5.8.9).
 */
@Component
@Profile("stress")
public class StressRunner implements CommandLineRunner {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final JdbcTemplate jdbc;
    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final String baseUrl;
    private final int concurrency;
    private final int initialStock;
    private final long dishId;
    private final String strategy;
    private final String isolation;
    private final String resultsDir;
    private long wallMillis;

    public StressRunner(JdbcTemplate jdbc, JwtService jwtService, ObjectMapper objectMapper,
                        @Value("${app.stress.base-url:http://127.0.0.1:8080}") String baseUrl,
                        @Value("${app.stress.concurrency:100}") int concurrency,
                        @Value("${app.stress.stock:10}") int initialStock,
                        @Value("${app.stress.dish-id:1}") long dishId,
                        @Value("${app.stress.strategy:atomic}") String strategy,
                        @Value("${app.stress.isolation:REPEATABLE_READ}") String isolation,
                        @Value("${app.stress.results-dir:../results}") String resultsDir) {
        this.jdbc = jdbc;
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.concurrency = Math.max(1, concurrency);
        this.initialStock = initialStock;
        this.dishId = dishId;
        this.strategy = strategy;
        this.isolation = isolation;
        this.resultsDir = resultsDir;
    }

    @Override
    public void run(String... args) {
        Integer originalStock = jdbc.queryForObject("SELECT stock FROM dish WHERE id = ?", Integer.class, dishId);
        if (originalStock == null) {
            System.err.println("Dish not found: " + dishId);
            System.exit(1);
        }
        int exitCode = 1;
        try {
            cleanup();
            jdbc.update("UPDATE dish SET stock = ? WHERE id = ?", initialStock, dishId);
            List<StressUser> users = prepareUsers();
            List<RequestResult> results = execute(users);
            Verification verification = verify();
            Summary summary = writeResults(results, verification);
            printSummary(summary);
            exitCode = 0;
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            try {
                cleanup();
                jdbc.update("UPDATE dish SET stock = ? WHERE id = ?", originalStock, dishId);
            } catch (Exception ex) {
                System.err.println("Cleanup failed: " + ex.getMessage());
            }
        }
        System.exit(exitCode);
    }

    private List<StressUser> prepareUsers() {
        Map<String, Object> dish = jdbc.queryForMap(
                "SELECT name, image, price FROM dish WHERE id = ?", dishId);
        String runId = Long.toString(System.currentTimeMillis(), 36);
        int phoneSeed = java.util.concurrent.ThreadLocalRandom.current().nextInt(10000);
        List<StressUser> users = new ArrayList<>();
        for (int i = 0; i < concurrency; i += 1) {
            String openid = "stress_" + runId + "_" + i;
            String name = "Stress " + i;
            String phone = String.format("139%04d%04d", phoneSeed, i);
            long userId = insertUser(openid, name, phone);
            long addressId = insertAddress(userId, phone);
            jdbc.update("INSERT INTO shopping_cart (name, image, user_id, dish_id, setmeal_id, dish_flavor, number, amount) "
                            + "VALUES (?, ?, ?, ?, NULL, NULL, 1, ?)",
                    dish.get("name"), dish.get("image"), userId, dishId, dish.get("price"));
            String token = jwtService.createToken(userId, "USER", null);
            users.add(new StressUser(userId, addressId, token));
        }
        return users;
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
                            + "VALUES (?, 'Stress', 1, ?, 'Stress address', 'Stress', 1)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, userId);
            statement.setString(2, phone);
            return statement;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    private List<RequestResult> execute(List<StressUser> users) throws Exception {
        List<RequestResult> results = new ArrayList<>();
        CountDownLatch ready = new CountDownLatch(users.size());
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<RequestResult>> futures = new ArrayList<>();
            int index = 0;
            for (StressUser user : users) {
                int seq = index++;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await(30, TimeUnit.SECONDS);
                    return sendOne(seq, user);
                }));
            }
            if (!ready.await(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Workers did not become ready");
            }
            long begin = System.nanoTime();
            start.countDown();
            for (Future<RequestResult> future : futures) {
                results.add(future.get(120, TimeUnit.SECONDS));
            }
            wallMillis = (System.nanoTime() - begin) / 1_000_000;
            System.out.printf("Concurrent requests completed in %.0f ms%n", (double) wallMillis);
        }
        return results;
    }

    private RequestResult sendOne(int seq, StressUser user) {
        long begin = System.nanoTime();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/user/checkout"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + user.token())
                    .header("Idempotency-Key", UUID.randomUUID().toString())
                    .header("X-Stock-Strategy", strategy)
                    .header("X-Isolation-Level", isolation)
                    .POST(HttpRequest.BodyPublishers.ofString("{}"))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            long latency = (System.nanoTime() - begin) / 1_000_000;
            JsonNode body = response.body().isEmpty() ? null : objectMapper.readTree(response.body());
            int code = body == null ? -1 : body.path("code").asInt(-1);
            long orderId = body == null ? 0 : body.path("data").path("orderId").asLong(0);
            return new RequestResult(seq, response.statusCode(), code, latency, orderId);
        } catch (Exception ex) {
            long latency = (System.nanoTime() - begin) / 1_000_000;
            return new RequestResult(seq, 0, -1, latency, 0);
        }
    }

    private Verification verify() {
        Integer finalStock = jdbc.queryForObject("SELECT stock FROM dish WHERE id = ?", Integer.class, dishId);
        int stock = finalStock == null ? 0 : finalStock;
        long orders = jdbc.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE user_id IN (SELECT id FROM `user` WHERE openid LIKE 'stress_%')",
                Long.class);
        return new Verification(stock, orders);
    }

    private Summary writeResults(List<RequestResult> results, Verification verification) throws Exception {
        Path dir = Paths.get(resultsDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String timestamp = LocalDateTime.now().format(TS);
        String safeIsolation = isolation.replace('-', '_');
        Path perRun = dir.resolve("stress_" + strategy + "_" + safeIsolation + "_N" + concurrency
                + "_" + timestamp + ".csv");
        StringBuilder csv = new StringBuilder("seq,httpStatus,code,latencyMs,orderId\n");
        for (RequestResult result : results) {
            csv.append(result.seq()).append(',').append(result.httpStatus()).append(',')
                    .append(result.code()).append(',').append(result.latencyMs()).append(',')
                    .append(result.orderId()).append('\n');
        }
        Files.writeString(perRun, csv.toString(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

        long success = results.stream().filter(r -> r.code() == 0).count();
        long failed422 = results.stream().filter(r -> r.code() == 42201 || r.code() == 42202
                || r.code() == 42200).count();
        long failedDb = results.size() - success - failed422;
        long[] p = percentiles(results);
        double throughput = wallMillis == 0 ? 0 : results.size() * 1000.0 / wallMillis;
        int sold = (int) success;
        int oversold = Math.max(0, sold - initialStock);
        boolean invariant = (initialStock - verification.finalStock()) == sold;

        Path summary = dir.resolve("stress_summary.csv");
        if (!Files.exists(summary)) {
            Files.writeString(summary,
                    "strategy,isolation,concurrency,initialStock,success,failed422,failedDb,"
                            + "finalStock,sold,oversold,invariant,p50Ms,p95Ms,throughput,orderCount,timestamp\n",
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE);
        }
        String row = String.join(",",
                strategy, isolation, String.valueOf(concurrency), String.valueOf(initialStock),
                String.valueOf(success), String.valueOf(failed422), String.valueOf(failedDb),
                String.valueOf(verification.finalStock()), String.valueOf(sold),
                String.valueOf(oversold), String.valueOf(invariant), String.valueOf(p[0]),
                String.valueOf(p[1]), String.format(java.util.Locale.ROOT, "%.2f", throughput),
                String.valueOf(verification.orderCount()), timestamp);
        Files.writeString(summary, row + "\n", StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        System.out.println("CSV: " + perRun);
        return new Summary(success, failed422, failedDb, verification.finalStock(), sold, oversold,
                invariant, p[0], p[1], throughput, verification.orderCount());
    }

    private long[] percentiles(List<RequestResult> results) {
        if (results.isEmpty()) {
            return new long[]{0, 0};
        }
        List<Long> sorted = results.stream().map(RequestResult::latencyMs).sorted(Comparator.naturalOrder()).toList();
        return new long[]{
                sorted.get((int) Math.floor((sorted.size() - 1) * 0.50)),
                sorted.get((int) Math.floor((sorted.size() - 1) * 0.95))
        };
    }

    private void printSummary(Summary summary) {
        System.out.println("| strategy | isolation | N | success | failed_422 | failed_db | finalStock | sold | oversold | invariant | p50 | p95 | throughput |");
        System.out.println("| :--- | :--- | --: | --: | --: | --: | --: | --: | --: | :--- | --: | --: | --: |");
        System.out.printf("| %s | %s | %d | %d | %d | %d | %d | %d | %d | %s | %d ms | %d ms | %.2f/s |%n",
                strategy, isolation, concurrency, summary.success(), summary.failed422(),
                summary.failedDb(), summary.finalStock(), summary.sold(), summary.oversold(),
                summary.invariant(), summary.p50(), summary.p95(), summary.throughput());
    }

    private void cleanup() {
        jdbc.update("DELETE FROM orders WHERE user_id IN "
                + "(SELECT id FROM `user` WHERE openid LIKE 'stress_%')");
        jdbc.update("DELETE FROM shopping_cart WHERE user_id IN "
                + "(SELECT id FROM `user` WHERE openid LIKE 'stress_%')");
        jdbc.update("DELETE FROM address_book WHERE user_id IN "
                + "(SELECT id FROM `user` WHERE openid LIKE 'stress_%')");
        jdbc.update("DELETE FROM `user` WHERE openid LIKE 'stress_%'");
    }

    private record StressUser(long userId, long addressId, String token) {
    }

    private record RequestResult(int seq, int httpStatus, int code, long latencyMs, long orderId) {
    }

    private record Verification(int finalStock, long orderCount) {
    }

    private record Summary(long success, long failed422, long failedDb, int finalStock, int sold,
                           int oversold, boolean invariant, long p50, long p95, double throughput,
                           long orderCount) {
    }
}
