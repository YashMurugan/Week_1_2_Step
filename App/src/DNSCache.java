import java.util.*;
class DNSEntry {
    String domain;
    String ipAddress;
    long expiryTime;
    public DNSEntry(String domain, String ipAddress, int ttlSeconds) {
        this.domain = domain;
        this.ipAddress = ipAddress;
        this.expiryTime = System.currentTimeMillis() + (ttlSeconds * 1000);
    }
    public boolean isExpired() {
        return System.currentTimeMillis() > expiryTime;
    }
}
public class DNSCache {

    private final int MAX_CACHE_SIZE = 5;

    // LRU Cache
    private LinkedHashMap<String, DNSEntry> cache =
            new LinkedHashMap<String, DNSEntry>(16, 0.75f, true) {
                protected boolean removeEldestEntry(Map.Entry<String, DNSEntry> eldest) {
                    return size() > MAX_CACHE_SIZE;
                }
            };

    private int cacheHits = 0;
    private int cacheMisses = 0;

    public synchronized String resolve(String domain) {

        long start = System.nanoTime();

        if (cache.containsKey(domain)) {

            DNSEntry entry = cache.get(domain);

            if (!entry.isExpired()) {
                cacheHits++;

                long time = (System.nanoTime() - start) / 1000000;
                System.out.println("Cache HIT → " + entry.ipAddress +
                        " (retrieved in " + time + " ms)");

                return entry.ipAddress;
            }

            cache.remove(domain);
            System.out.println("Cache EXPIRED for " + domain);
        }

        cacheMisses++;
        String ip = queryUpstreamDNS(domain);

        cache.put(domain, new DNSEntry(domain, ip, 300));

        System.out.println("Cache MISS → Query upstream → " + ip);

        return ip;
    }
    private String queryUpstreamDNS(String domain) {

        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        return "172.217." + new Random().nextInt(100) + "." + new Random().nextInt(255);
    }

    public void getCacheStats() {
        int total = cacheHits + cacheMisses;
        double hitRate = total == 0 ? 0 : ((double) cacheHits / total) * 100;
        System.out.println("Cache Hits: " + cacheHits);
        System.out.println("Cache Misses: " + cacheMisses);
        System.out.println("Hit Rate: " + hitRate + "%");
    }
    public void startCleanupThread() {
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                synchronized (this) {
                    Iterator<Map.Entry<String, DNSEntry>> iterator = cache.entrySet().iterator();
                    while (iterator.hasNext()) {
                        Map.Entry<String, DNSEntry> entry = iterator.next();
                        if (entry.getValue().isExpired()) {
                            iterator.remove();
                        }
                    }
                }
            }

        }).start();
    }
    public static void main(String[] args) {
        DNSCache dns = new DNSCache();
        dns.startCleanupThread();
        dns.resolve("google.com");
        dns.resolve("google.com");

        dns.resolve("openai.com");
        dns.resolve("google.com");

        dns.getCacheStats();
    }
}