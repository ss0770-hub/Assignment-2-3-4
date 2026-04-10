import java.util.*;

class PlagiarismDetector {

    // 🔹 n-gram size
    private static final int N = 5;

    // 🔹 n-gram → set of document IDs
    private HashMap<String, Set<String>> index = new HashMap<>();

    // 🔹 document → its n-grams
    private HashMap<String, List<String>> docNGrams = new HashMap<>();

    // 🔹 Add document to database
    public void addDocument(String docId, String text) {
        List<String> ngrams = generateNGrams(text);
        docNGrams.put(docId, ngrams);

        for (String gram : ngrams) {
            index.putIfAbsent(gram, new HashSet<>());
            index.get(gram).add(docId);
        }
    }

    // 🔹 Generate n-grams
    private List<String> generateNGrams(String text) {
        List<String> result = new ArrayList<>();
        String[] words = text.toLowerCase().split("\\s+");

        for (int i = 0; i <= words.length - N; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < N; j++) {
                sb.append(words[i + j]).append(" ");
            }
            result.add(sb.toString().trim());
        }
        return result;
    }

    // 🔹 Analyze new document
    public void analyzeDocument(String docId, String text) {
        List<String> ngrams = generateNGrams(text);

        System.out.println("Analyzing: " + docId);
        System.out.println("Extracted " + ngrams.size() + " n-grams");

        // 🔹 Count matches per document
        HashMap<String, Integer> matchCount = new HashMap<>();

        for (String gram : ngrams) {
            if (index.containsKey(gram)) {
                for (String otherDoc : index.get(gram)) {
                    matchCount.put(otherDoc, matchCount.getOrDefault(otherDoc, 0) + 1);
                }
            }
        }

        // 🔹 Calculate similarity
        for (String otherDoc : matchCount.keySet()) {
            int matches = matchCount.get(otherDoc);
            int total = ngrams.size();

            double similarity = (matches * 100.0) / total;

            System.out.println("→ Found " + matches + " matching n-grams with \"" + otherDoc + "\"");
            System.out.printf("→ Similarity: %.1f%% ", similarity);

            if (similarity > 60) {
                System.out.println("(PLAGIARISM DETECTED)");
            } else if (similarity > 10) {
                System.out.println("(Suspicious)");
            } else {
                System.out.println("(Safe)");
            }
        }
    }
}

public class Assignment234 {
    public static void main(String[] args) {

        PlagiarismDetector detector = new PlagiarismDetector();

        // 🔹 Add existing documents
        detector.addDocument("essay_089.txt",
                "Artificial intelligence is transforming the world with modern technologies and innovations");

        detector.addDocument("essay_092.txt",
                "Machine learning and artificial intelligence are transforming the world with modern technologies");

        // 🔹 New document to analyze
        String newEssay = "Artificial intelligence is transforming the world with modern technologies";

        detector.analyzeDocument("essay_123.txt", newEssay);
    }
}