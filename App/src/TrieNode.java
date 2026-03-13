import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

class TrieNode {
    Map<Character, TrieNode> children = new HashMap<>();
    AtomicInteger frequency = new AtomicInteger(0);
    List<String> topCompletions = new ArrayList<>(); // Cache top 10
    String fullQuery = "";
}

class AutocompleteSystem {
    private final TrieNode root = new TrieNode();
    private final ConcurrentHashMap<String, AtomicInteger> queryFreq = new ConcurrentHashMap<>();
    private final int MAX_SUGGESTIONS = 10;

    public void updateFrequency(String query) {
        queryFreq.computeIfAbsent(query, k -> new AtomicInteger(0)).incrementAndGet();

        TrieNode node = root;
        for (char c : query.toLowerCase().toCharArray()) {
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
        }
        node.frequency.incrementAndGet();
        node.fullQuery = query;

        updatePrefixCache(node, query);
    }

    public List<String> search(String prefix) {
        TrieNode node = getPrefixNode(prefix.toLowerCase());
        if (node == null) return Collections.emptyList();

        if (!node.topCompletions.isEmpty()) {
            return new ArrayList<>(node.topCompletions);
        }
        PriorityQueue<QueryResult> heap = new PriorityQueue<>(
                (a, b) -> Integer.compare(b.freq, a.freq)
        );
        collectCompletions(node, prefix, heap);
        List<String> result = new ArrayList<>();
        while (!heap.isEmpty() && result.size() < MAX_SUGGESTIONS) {
            result.add(heap.poll().toString());
        }
        node.topCompletions.clear();
        node.topCompletions.addAll(result);
        return result;
    }
    private void collectCompletions(TrieNode node, String prefix,
                                    PriorityQueue<QueryResult> heap) {
        if (node.frequency.get() > 0) {
            heap.offer(new QueryResult(prefix + node.fullQuery, node.frequency.get()));
        }
        for (TrieNode child : node.children.values()) {
            if (heap.size() > MAX_SUGGESTIONS * 2) break; // Early termination
            collectCompletions(child, prefix, heap);
        }
    }
    private TrieNode getPrefixNode(String prefix) {
        TrieNode node = root;
        for (char c : prefix.toCharArray()) {
            node = node.children.get(c);
            if (node == null) return null;
        }
        return node;
    }
    private void updatePrefixCache(TrieNode node, String query) {
        TrieNode parent = getParentNode(query);
        if (parent != null) {
            parent.topCompletions.clear();
        }
    }
    private TrieNode getParentNode(String query) {
        if (query.isEmpty()) return null;
        TrieNode node = root;
        for (int i = 0; i < query.length() - 1; i++) {
            node = node.children.get(query.charAt(i));
            if (node == null) return null;
        }
        return node;
    }
    public List<String> searchWithTypos(String prefix) {
        List<String> exact = search(prefix);
        if (!exact.isEmpty()) return exact;
        return fuzzySearch(prefix);
    }
    private List<String> fuzzySearch(String prefix) {
        return queryFreq.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue().get(), a.getValue().get()))
                .limit(MAX_SUGGESTIONS)
                .map(e -> e.getKey() + " (" + e.getValue().get() + " searches)")
                .collect(Collectors.toList());
    }
    static class QueryResult {
        final String suggestion;
        final int freq;
        QueryResult(String suggestion, int freq) {
            this.suggestion = suggestion;
            this.freq = freq;
        }
        @Override
        public String toString() {
            return suggestion + " (" + freq + " searches)";
        }
    }

    public void loadDataset(List<String> queries) {
        for (String query : queries) {
            updateFrequency(query);
        }
    }

    public static void main(String[] args) throws Exception {
        AutocompleteSystem auto = new AutocompleteSystem();
        for (int i = 0; i < 1234567; i++) auto.updateFrequency("jav tutorial");
        for (int i = 0; i < 987654; i++) auto.updateFrequency("javscript");
        for (int i = 0; i < 456789; i++) auto.updateFrequency("jav download");
        List<String> results = auto.search("jav");
        System.out.println("jav →");
        for (int i = 0; i < results.size(); i++) {
            System.out.println((i+1) + ". " + results.get(i));
        }
    }
}
