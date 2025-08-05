package com.luanvv.idgenerator.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicInteger;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.SecureRandom;

@Service
public class IdGeneratorService {
    
    private static final int MAX_COUNTER = 4096;
    private final AtomicLong sequenceCounter = new AtomicLong(1);
    private final AtomicInteger concatenationCounter = new AtomicInteger(0);
    private final SecureRandom random = new SecureRandom();
    
    @Value("${POD_NAME:unknown}")
    private String podName;
    
    @Value("${POD_IP:unknown}")
    private String podIp;
    
    @Value("${POD_NAMESPACE:default}")
    private String podNamespace;
    
    @Value("${NODE_NAME:unknown}")
    private String nodeName;
    
    private String podId;
    private String shortPodId;
    private int podOrdinal = -1;
    
    @PostConstruct
    public void init() {
        this.podId = determinePodId();
        this.shortPodId = podId.length() > 8 ? podId.substring(0, 8) : podId;
        this.podOrdinal = extractOrdinalFromPodName();
        
        // Initialize sequence counter with pod-specific starting point to avoid collisions
        long initialValue = Math.abs(podId.hashCode() % 1000) * 10000L + 1;
        sequenceCounter.set(initialValue);
    }
    
    // Extract pod identifier from pod name (last part after last dash)
    private String determinePodId() {
        // Strategy 1: Use pod name (Deployment creates random suffixes)
        if (podName != null && !podName.equals("unknown")) {
            String[] parts = podName.split("-");
            if (parts.length > 0) {
                return parts[parts.length - 1]; // Get last part (usually random hash)
            }
        }
        
        // Strategy 2: Use hostname
        try {
            String hostname = InetAddress.getLocalHost().getHostName();
            String[] parts = hostname.split("-");
            if (parts.length > 0) {
                return parts[parts.length - 1];
            }
        } catch (UnknownHostException e) {
            // Continue to next strategy
        }
        
        // Strategy 3: Use last octet of IP address
        if (podIp != null && !podIp.equals("unknown")) {
            String[] ipParts = podIp.split("\\.");
            if (ipParts.length == 4) {
                return "ip" + ipParts[3];
            }
        }
        
        // Strategy 4: Generate random ID (fallback)
        return String.format("%08x", random.nextInt());
    }
    
    private int extractOrdinalFromPodName() {
        if (podName != null && !podName.equals("unknown")) {
            // For StatefulSet, pod names end with ordinal number (e.g., myapp-0, myapp-1)
            String[] parts = podName.split("-");
            String lastPart = parts[parts.length - 1];
            try {
                return Integer.parseInt(lastPart);
            } catch (NumberFormatException e) {
                // Not a StatefulSet pod
            }
        }
        return -1;
    }
    
    public String getPodInfo() {
        return String.format("Pod: %s, ID: %s, Ordinal: %d, IP: %s, Node: %s", 
                           podName, shortPodId, podOrdinal, podIp, nodeName);
    }
    
    public String generateUUID() {
        return UUID.randomUUID().toString();
    }
    
    public Long generateSequentialId() {
        return sequenceCounter.getAndIncrement();
    }
    
    /**
     * Generates a concatenated ID using current timestamp, pod ID, and a wrapped counter.
     * This method is thread-safe and ensures the counter wraps around at MAX_COUNTER.
     * @return A string in the format "timestamp-podId-counter"
     * where timestamp is the current time in milliseconds, podId is the unique identifier for the pod,
     * and counter is a thread-safe incrementing value that wraps around at MAX_COUNTER.
     * podId and counter will have 4 fixed characters
     */
    public String generateConcatenation() {
        return "%d%04d%04d".formatted(
            System.currentTimeMillis(),
            Integer.parseInt(podId),
            getNextWrappedCounter()
        );
    }
    
    /**
     * Thread-safe method to get next counter value with wrapping at MAX_COUNTER
     * Uses accumulateAndGet for flexible increment operations
     */
    private int getNextWrappedCounter() {
        return concatenationCounter.accumulateAndGet(1, (current, increment) -> 
            (current + increment) % MAX_COUNTER);
    }
    
    public String getPodId() {
        return podId;
    }
    
    public String getShortPodId() {
        return shortPodId;
    }
    
    /**
     * Test method to verify counter wrapping behavior
     * This method is useful for debugging and testing
     */
    public void testCounterWrapping() {
        System.out.println("Testing counter wrapping:");
        
        // Set counter close to max for testing
        concatenationCounter.set(MAX_COUNTER - 3);
        
        for (int i = 0; i < 6; i++) {
            int value = getNextWrappedCounter();
            System.out.println("Counter value: " + value);
        }
    }
    
    /**
     * Get current counter value (for monitoring/debugging)
     */
    public int getCurrentCounterValue() {
        return concatenationCounter.get();
    }
}
