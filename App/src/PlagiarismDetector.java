import java.util.*;
public class PlagiarismDetector {
    private HashMap<String, Set<String>> nGramIndex = new HashMap<>();
    private HashMap<String, List<String>> documentNGrams = new HashMap<>();
    private int N = 5;
    public void addDocument(String docId, String text) {
        List<String> ngrams = generateNGrams(text);
        documentNGrams.put(docId, ngrams);
        for (String gram : ngrams) {
            nGramIndex.putIfAbsent(gram, new HashSet<>());
            nGramIndex.get(gram).add(docId);
        }
    }
    private List<String> generateNGrams(String text) {
        String[] words = text.toLowerCase().split("\\s+");
        List<String> grams = new ArrayList<>();
        for (int i = 0; i <= words.length - N; i++) {
            StringBuilder gram = new StringBuilder();
            for (int j = 0; j < N; j++) {
                gram.append(words[i + j]).append(" ");
            }
            grams.add(gram.toString().trim());
        }
        return grams;
    }
    public void analyzeDocument(String docId, String text) {
        List<String> newDocNGrams = generateNGrams(text);
        System.out.println("Extracted " + newDocNGrams.size() + " n-grams");
        HashMap<String, Integer> matchCounts = new HashMap<>();
        for (String gram : newDocNGrams) {
            if (nGramIndex.containsKey(gram)) {
                for (String existingDoc : nGramIndex.get(gram)) {
                    matchCounts.put(existingDoc,
                            matchCounts.getOrDefault(existingDoc, 0) + 1);
                }
            }
        }
        for (String doc : matchCounts.keySet()) {
            int matches = matchCounts.get(doc);
            double similarity =
                    (matches * 100.0) / newDocNGrams.size();
            System.out.println("Found " + matches +
                    " matching n-grams with \"" + doc + "\"");
            System.out.printf("Similarity: %.2f%% ", similarity);
            if (similarity > 60) {
                System.out.println("(PLAGIARISM DETECTED)");
            } else if (similarity > 15) {
                System.out.println("(Suspicious)");
            } else {
                System.out.println("(Safe)");
            }
            System.out.println();
        }
    }
    public static void main(String[] args) {
        PlagiarismDetector detector = new PlagiarismDetector();
        detector.addDocument("essay_089",
                "machine learning is a field of artificial intelligence that allows systems to learn automatically");
        detector.addDocument("essay_092",
                "machine learning is a field of artificial intelligence that allows computers to learn from data");
        detector.analyzeDocument("essay_123",
                "machine learning is a field of artificial intelligence that allows computers to learn from data");
    }
}