import java.util.*;
class Video {
    String videoId;
    String content;
    public Video(String videoId, String content) {
        this.videoId = videoId;
        this.content = content;
    }
}
public class MultiLevelCache {
    private final int L1_SIZE = 10000;
    private final int L2_SIZE = 100000;
    private Map<String, Video> L1Cache;
    private Map<String, Video> L2Cache;

    private HashMap<String, Integer> accessCount = new HashMap<>();
    private int l1Hits = 0;
    private int l2Hits = 0;
    private int l3Hits = 0;
    public MultiLevelCache() {
        L1Cache = new LinkedHashMap<String, Video>(L1_SIZE, 0.75f, true) {
            protected boolean removeEldestEntry(Map.Entry<String, Video> eldest) {
                return size() > L1_SIZE;
            }
        };
        L2Cache = new LinkedHashMap<String, Video>(L2_SIZE, 0.75f, true) {
            protected boolean removeEldestEntry(Map.Entry<String, Video> eldest) {
                return size() > L2_SIZE;
            }
        };
    }

    private Video fetchFromDatabase(String videoId) {
        try {
            Thread.sleep(150); // simulate DB latency
        } catch (Exception e) {}

        return new Video(videoId, "VideoContent_" + videoId);
    }

    public synchronized Video getVideo(String videoId) {

        long start = System.currentTimeMillis();

        if (L1Cache.containsKey(videoId)) {
            l1Hits++;
            System.out.println("L1 Cache HIT (0.5ms)");
            return L1Cache.get(videoId);
        }
        System.out.println("L1 Cache MISS");

        if (L2Cache.containsKey(videoId)) {
            l2Hits++;
            Video video = L2Cache.get(videoId);
            promoteToL1(videoId, video);
            System.out.println("L2 Cache HIT (5ms)");
            return video;
        }
        System.out.println("L2 Cache MISS");

        l3Hits++;

        Video video = fetchFromDatabase(videoId);

        L2Cache.put(videoId, video);

        System.out.println("L3 Database HIT (150ms)");

        return video;
    }

    private void promoteToL1(String videoId, Video video) {

        int count = accessCount.getOrDefault(videoId, 0) + 1;
        accessCount.put(videoId, count);

        if (count > 2) {
            L1Cache.put(videoId, video);
            System.out.println("Promoted " + videoId + " to L1");
        }
    }

    public void getStatistics() {

        int total = l1Hits + l2Hits + l3Hits;

        double l1Rate = (l1Hits * 100.0) / total;
        double l2Rate = (l2Hits * 100.0) / total;
        double l3Rate = (l3Hits * 100.0) / total;
        System.out.println("\nCache Statistics");
        System.out.println("L1 Hit Rate: " + l1Rate + "% Avg Time: 0.5ms");
        System.out.println("L2 Hit Rate: " + l2Rate + "% Avg Time: 5ms");
        System.out.println("L3 Hit Rate: " + l3Rate + "% Avg Time: 150ms");
    }
    public static void main(String[] args) {

        MultiLevelCache cache = new MultiLevelCache();
        cache.getVideo("video_123");
        cache.getVideo("video_123");
        cache.getVideo("video_123");
        cache.getVideo("video_999");
        cache.getStatistics();
    }
}