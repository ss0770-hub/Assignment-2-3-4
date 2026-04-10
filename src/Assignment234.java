import java.util.*;
import java.util.concurrent.*;

class DNSEntry {
    String domain;
    String ipAddress;
    long expiryTime;

    DNSEntry(String domain, String ipAddress, long ttlSeconds) {
        this.domain = domain;
        this.ipAddress = ipAddress;
        this.expiryTime = System.currentTimeMillis() + (ttlSeconds * 1000);
    }

    boolean isExpired() {
        return System.currentTimeMillis() > expiryTime;
    }
}

class DNSCache {

    // 🔹 LRU Cache using LinkedHashMap
    private final int capacity;
    private final LinkedHashMap<String, DNSEntry> cache;

    // 🔹 Metrics
    private int hits = 0;
    private int misses = 0;
    private long totalLookupTime = 0;
    private int totalRequests = 0;

    public DNSCache(int capacity) {
        this.capacity = capacity;

        this.cache = new LinkedHashMap<String, DNSEntry>(capacity, 0.75f, true) {
            protected boolean removeEldestEntry(Map.Entry<String, DNSEntry> eldest) {
                return size() > DNSCache.this.capacity;
            }
        };

        startCleanupThread();
    }

    // 🔹 Resolve domain
    public synchronized String resolve(String domain) {
        long startTime = System.nanoTime();
        totalRequests++;

        DNSEntry entry = cache.get(domain);

        if (entry != null) {
            if (!entry.isExpired()) {
                hits++;
                totalLookupTime += (System.nanoTime() - startTime);
                return "Cache HIT → " + entry.ipAddress;
            } else {
                cache.remove(domain);
            }
        }

        // ❌ Cache miss → simulate upstream DNS query
        misses++;
        String newIP = queryUpstreamDNS(domain);

        DNSEntry newEntry = new DNSEntry(domain, newIP, 5); // TTL = 5 sec (demo)
        cache.put(domain, newEntry);

        totalLookupTime += (System.nanoTime() - startTime);
        return "Cache MISS → " + newIP;
    }

    // 🔹 Simulated upstream DNS query
    private String queryUpstreamDNS(String domain) {
        try {
            Thread.sleep(100); // simulate 100ms delay
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        return "172.217." + new Random().nextInt(255) + "." + new Random().nextInt(255);
    }

    // 🔹 Cleanup expired entries (runs in background)
    private void startCleanupThread() {
        Thread cleaner = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(2000); // run every 2 sec

                    synchronized (this) {
                        Iterator<Map.Entry<String, DNSEntry>> it = cache.entrySet().iterator();
                        while (it.hasNext()) {
                            Map.Entry<String, DNSEntry> entry = it.next();
                            if (entry.getValue().isExpired()) {
                                it.remove();
                            }
                        }
                    }

                } catch (InterruptedException e) {
                    break;
                }
            }
        });

        cleaner.setDaemon(true);
        cleaner.start();
    }

    // 🔹 Cache statistics
    public synchronized void getCacheStats() {
        double hitRate = totalRequests == 0 ? 0 : (hits * 100.0 / totalRequests);
        double avgTimeMs = totalRequests == 0 ? 0 : (totalLookupTime / 1_000_000.0 / totalRequests);

        System.out.println("\n📊 Cache Stats:");
        System.out.println("Hits: " + hits);
        System.out.println("Misses: " + misses);
        System.out.printf("Hit Rate: %.2f%%\n", hitRate);
        System.out.printf("Avg Lookup Time: %.2f ms\n", avgTimeMs);
    }
}

public class Assignment234 {
    public static void main(String[] args) throws InterruptedException {

        DNSCache dnsCache = new DNSCache(3); // capacity = 3 (LRU)

        // 🔹 First request → MISS
        System.out.println(dnsCache.resolve("google.com"));

        // 🔹 Second request → HIT
        System.out.println(dnsCache.resolve("google.com"));

        // 🔹 More domains
        System.out.println(dnsCache.resolve("yahoo.com"));
        System.out.println(dnsCache.resolve("openai.com"));

        // 🔹 Trigger LRU eviction
        System.out.println(dnsCache.resolve("github.com"));

        // 🔹 Wait for TTL expiry
        System.out.println("\n⏳ Waiting for TTL to expire...");
        Thread.sleep(6000);

        // 🔹 Expired → MISS again
        System.out.println(dnsCache.resolve("google.com"));

        // 🔹 Stats
        dnsCache.getCacheStats();
    }
}