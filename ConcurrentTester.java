import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.time.Instant;

/**
 * Concurrent tester for the ID Generator application using Java Virtual Threads.
 * Tests the thread-safety of the concatenation endpoint under parallel load.
 */
public class ConcurrentTester {
    
    private static final String BASE_URL = "http://localhost/api/v1/ids/concatenation";
    private static final int DEFAULT_REQUESTS = 100_000;
    private static final int DEFAULT_CONCURRENT_THREADS = 1000;
    
    private final HttpClient httpClient;
    private final AtomicInteger successCount = new AtomicInteger(0);
    private final AtomicInteger errorCount = new AtomicInteger(0);
    private final AtomicLong totalResponseTime = new AtomicLong(0);
    private final ConcurrentHashMap<String, Integer> podCounts = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Integer> idCounts = new ConcurrentHashMap<>();
    
    public ConcurrentTester() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .executor(Executors.newVirtualThreadPerTaskExecutor()) // Use Virtual Threads!
                .build();
    }
    
    /**
     * Send a single HTTP request and collect statistics
     */
    private CompletableFuture<Void> sendRequest(int requestId) {
        return CompletableFuture.runAsync(() -> {
            long startTime = System.currentTimeMillis();
            
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL))
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();
                
                HttpResponse<String> response = httpClient.send(request, 
                        HttpResponse.BodyHandlers.ofString());
                
                long endTime = System.currentTimeMillis();
                long responseTime = endTime - startTime;
                totalResponseTime.addAndGet(responseTime);
                
                if (response.statusCode() == 200) {
                    successCount.incrementAndGet();
                    analyzeResponse(response.body(), requestId, responseTime);
                } else {
                    errorCount.incrementAndGet();
                    System.err.printf("[%d] HTTP Error: %d%n", requestId, response.statusCode());
                }
                
            } catch (Exception e) {
                errorCount.incrementAndGet();
                System.err.printf("[%d] Request failed: %s%n", requestId, e.getMessage());
            }
        }, httpClient.executor().orElse(Executors.newVirtualThreadPerTaskExecutor()));
    }
    
    /**
     * Parse and analyze the JSON response
     */
    private void analyzeResponse(String responseBody, int requestId, long responseTime) {
        try {
            // Simple JSON parsing (assuming format: {"id":"...","serverId":"...","type":"...",...})
            String serverId = extractJsonValue(responseBody, "serverId");
            String id = extractJsonValue(responseBody, "id");
            
            if (serverId != null) {
                podCounts.merge("pod-" + serverId, 1, Integer::sum);
            }
            
            if (id != null) {
                // Check for duplicate IDs (should never happen with proper thread safety)
                Integer prevCount = idCounts.put(id, 1);
                if (prevCount != null) {
                    System.err.printf("🚨 DUPLICATE ID DETECTED: %s (Request %d)%n", id, requestId);
                }
            }
            
            // Print some successful requests for visibility
            if (requestId % 10 == 0 || responseTime > 1000) {
                System.out.printf("[%d] ✅ Pod: %s, ID: %s, Time: %dms%n", 
                    requestId, serverId, id, responseTime);
            }
            
        } catch (Exception e) {
            System.err.printf("[%d] Response parsing failed: %s%n", requestId, e.getMessage());
        }
    }
    
    /**
     * Simple JSON value extractor (basic implementation)
     */
    private String extractJsonValue(String json, String key) {
        String searchPattern = "\"" + key + "\":\"";
        int startIndex = json.indexOf(searchPattern);
        if (startIndex == -1) return null;
        
        startIndex += searchPattern.length();
        int endIndex = json.indexOf("\"", startIndex);
        if (endIndex == -1) return null;
        
        return json.substring(startIndex, endIndex);
    }
    
    /**
     * Run the concurrent test
     */
    public void runTest(int totalRequests, int concurrentLevel) {
        System.out.printf("🚀 Starting Concurrent Test with Virtual Threads%n");
        System.out.printf("📊 Total Requests: %d, Concurrent Level: %d%n", totalRequests, concurrentLevel);
        System.out.printf("🎯 Target Endpoint: %s%n", BASE_URL);
        System.out.println("⏱️ Starting test...\n");
        
        long testStartTime = System.currentTimeMillis();
        
        // Create batches to control concurrency
        List<CompletableFuture<Void>> allFutures = new ArrayList<>();
        
        for (int i = 0; i < totalRequests; i += concurrentLevel) {
            List<CompletableFuture<Void>> batchFutures = new ArrayList<>();
            
            // Create batch of concurrent requests
            int batchEnd = Math.min(i + concurrentLevel, totalRequests);
            for (int j = i; j < batchEnd; j++) {
                batchFutures.add(sendRequest(j + 1));
            }
            
            // Wait for this batch to complete before starting next batch
            CompletableFuture<Void> batchCompletion = CompletableFuture.allOf(
                batchFutures.toArray(new CompletableFuture[0]));
            
            allFutures.add(batchCompletion);
            
            try {
                batchCompletion.join(); // Wait for batch completion
                Thread.sleep(10); // Small delay between batches
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        // Wait for all requests to complete
        CompletableFuture.allOf(allFutures.toArray(new CompletableFuture[0])).join();
        
        long testEndTime = System.currentTimeMillis();
        long totalTestTime = testEndTime - testStartTime;
        
        printResults(totalTestTime);
    }
    
    /**
     * Print test results and statistics
     */
    private void printResults(long totalTestTime) {
        System.out.printf("%n📋 TEST RESULTS%n");
        System.out.println("=".repeat(50));
        
        int total = successCount.get() + errorCount.get();
        double successRate = total > 0 ? (successCount.get() * 100.0 / total) : 0;
        double avgResponseTime = successCount.get() > 0 ? 
            (totalResponseTime.get() / (double) successCount.get()) : 0;
        
        System.out.printf("✅ Successful Requests: %d%n", successCount.get());
        System.out.printf("❌ Failed Requests: %d%n", errorCount.get());
        System.out.printf("📈 Success Rate: %.2f%%%n", successRate);
        System.out.printf("⏱️ Total Test Time: %dms%n", totalTestTime);
        System.out.printf("⚡ Average Response Time: %.2fms%n", avgResponseTime);
        System.out.printf("🔄 Requests/Second: %.2f%n", 
            total > 0 ? (total * 1000.0 / totalTestTime) : 0);
        
        System.out.printf("%n🏠 Load Distribution Across Pods:%n");
        podCounts.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> System.out.printf("  %s: %d requests%n", 
                entry.getKey(), entry.getValue()));
        
        System.out.printf("%n🆔 Unique IDs Generated: %d%n", idCounts.size());
        System.out.printf("🔍 Duplicate IDs Found: %d%n", 
            successCount.get() - idCounts.size());
        
        if (successCount.get() - idCounts.size() > 0) {
            System.out.println("🚨 WARNING: Duplicate IDs detected! Thread safety might be compromised.");
        } else {
            System.out.println("✅ All generated IDs are unique - Thread safety verified!");
        }
    }
    
    public static void main(String[] args) {
        int requests = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_REQUESTS;
        int concurrent = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_CONCURRENT_THREADS;
        
        ConcurrentTester tester = new ConcurrentTester();
        tester.runTest(requests, concurrent);
        
        System.out.println("\n🎉 Test completed!");
    }
}
