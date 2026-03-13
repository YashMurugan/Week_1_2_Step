import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
public class RealTimeAnalyticsDashboard {
    private final ConcurrentHashMap<String, AtomicLong> pageViews = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Set<String>> uniqueVisitors = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicLong> trafficSources = new ConcurrentHashMap<>();
    private final PriorityQueue<PageStats> topPages = new PriorityQueue<>(
            (a, b) -> Long.compare(b.views.get(), a.views.get())
    );
    private final Object lock = new Object();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    static class PageStats {
        final String url;
        final AtomicLong views;
        final Set<String> visitors;
        PageStats(String url, AtomicLong views, Set<String> visitors) {
            this.url = url;
            this.views = views;
            this.visitors = visitors;
        }
    }
    public RealTimeAnalyticsDashboard() {
        // Clean and update top pages every 5 seconds
        scheduler.scheduleAtFixedRate(this::updateTopPages, 0, 5, TimeUnit.SECONDS);
    }
    public void processEvent(Map<String, String> event) {
        String url = event.get("url");
        String userId = event.get("userId");
        String source = event.get("source");

        pageViews.computeIfAbsent(url, k -> new AtomicLong(0)).incrementAndGet();

        uniqueVisitors.computeIfAbsent(url, k -> ConcurrentHashMap.newKeySet()).add(userId);

        trafficSources.computeIfAbsent(source, k -> new AtomicLong(0)).incrementAndGet();
    }
    private void updateTopPages() {
        synchronized (lock) {
            topPages.clear();
            for (Map.Entry<String, AtomicLong> entry : pageViews.entrySet()) {
                String url = entry.getKey();
                Set<String> visitors = uniqueVisitors.getOrDefault(url, Collections.emptySet());
                topPages.offer(new PageStats(url, entry.getValue(), visitors));
            }
            PriorityQueue<PageStats> temp = new PriorityQueue<>(topPages);
            topPages.clear();
            for (int i = 0; i < 10 && !temp.isEmpty(); i++) {
                topPages.offer(temp.poll());
            }
        }
    }
    public String getDashboard() {
        synchronized (lock) {
            StringBuilder sb = new StringBuilder("Top Pages:\n");
            int rank = 1;
            while (!topPages.isEmpty() && rank <= 10) {
                PageStats stats = topPages.poll();
                long views = stats.views.get();
                long unique = stats.visitors.size();
                sb.append(rank).append(". ").append(stats.url)
                        .append(" - ").append(views).append(" views (")
                        .append(unique).append(" unique)\n");
                rank++;
            }
            return sb.toString();
        }
    }
    public void shutdown() {
        scheduler.shutdown();
    }
    public static void main(String[] args) throws InterruptedException {
        RealTimeAnalyticsDashboard dashboard = new RealTimeAnalyticsDashboard();

        Map<String, String> event1 = Map.of("url", "/article/breaking-news",
                "userId", "user_123", "source", "google");
        Map<String, String> event2 = Map.of("url", "/article/breaking-news",
                "userId", "user_456", "source", "facebook");
        Map<String, String> event3 = Map.of("url", "/sports/championship",
                "userId", "user_789", "source", "direct");
        dashboard.processEvent(event1);
        dashboard.processEvent(event2);
        dashboard.processEvent(event3);
        Thread.sleep(6000);
        System.out.println(dashboard.getDashboard());
        dashboard.shutdown();
    }
}
