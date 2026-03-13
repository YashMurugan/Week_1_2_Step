import java.util.*;
public class UsernameChecker {

    private HashMap<String, Integer> userMap = new HashMap<>();

    private HashMap<String, Integer> attemptMap = new HashMap<>();

    public UsernameChecker() {
        userMap.put("john_doe", 101);
        userMap.put("admin", 1);
        userMap.put("alice", 102);
    }

    public boolean checkAvailability(String username) {

        attemptMap.put(username, attemptMap.getOrDefault(username, 0) + 1);

        return !userMap.containsKey(username);
    }

    public List<String> suggestAlternatives(String username) {

        List<String> suggestions = new ArrayList<>();

        for (int i = 1; i <= 5; i++) {
            String suggestion = username + i;

            if (!userMap.containsKey(suggestion)) {
                suggestions.add(suggestion);
            }
        }

        if (username.contains("_")) {
            String alt = username.replace("_", ".");
            if (!userMap.containsKey(alt)) {
                suggestions.add(alt);
            }
        }

        return suggestions;
    }

    public void registerUser(String username, int userId) {
        userMap.put(username, userId);
    }

    public String getMostAttempted() {

        String mostAttempted = "";
        int maxAttempts = 0;

        for (Map.Entry<String, Integer> entry : attemptMap.entrySet()) {

            if (entry.getValue() > maxAttempts) {
                maxAttempts = entry.getValue();
                mostAttempted = entry.getKey();
            }
        }

        return mostAttempted + " (" + maxAttempts + " attempts)";
    }

    public static void main(String[] args) {

        UsernameChecker checker = new UsernameChecker();

        System.out.println("john_doe available? " +
                checker.checkAvailability("john_doe"));

        System.out.println("jane_smith available? " +
                checker.checkAvailability("jane_smith"));

        System.out.println("Suggestions for john_doe: " +
                checker.suggestAlternatives("john_doe"));

        checker.checkAvailability("admin");
        checker.checkAvailability("admin");
        checker.checkAvailability("admin");

        System.out.println("Most attempted username: " +
                checker.getMostAttempted());
    }
}
