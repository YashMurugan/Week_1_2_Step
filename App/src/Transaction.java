import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

class Transaction {
    long id;
    double amount;
    String merchant;
    long timestamp; // milliseconds
    String account;
    Transaction(long id, double amount, String merchant, String time, String account) {
        this.id = id;
        this.amount = amount;
        this.merchant = merchant;
        this.account = account;
        this.timestamp = parseTime(time);
    }

    private long parseTime(String time) {
        return System.currentTimeMillis() - (23 * 3600 * 1000) +
                (Integer.parseInt(time.split(":")[0]) * 3600 +
                        Integer.parseInt(time.split(":")[1]) * 60) * 1000;
    }
    @Override
    public String toString() {
        return String.format("id:%d", id);
    }
}
class FraudDetectionSystem {
    private final ConcurrentHashMap<Double, List<Transaction>> amountToTx = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, Set<String>>>
            merchantToAmountToAccounts = new ConcurrentHashMap<>();
    private final List<Transaction> recentTx = new ArrayList<>();
    public List<List<Transaction>> findTwoSum(double target) {
        List<List<Transaction>> pairs = new ArrayList<>();
        Map<Double, Transaction> complementMap = new HashMap<>();
        for (Transaction tx : recentTx) {
            double complement = target - tx.amount;
            if (complementMap.containsKey(complement)) {
                pairs.add(Arrays.asList(complementMap.get(complement), tx));
            }
            complementMap.put(tx.amount, tx);
        }
        return pairs;
    }
    public List<Map<String, Object>> detectDuplicates() {
        List<Map<String, Object>> duplicates = new ArrayList<>();
        for (var entry : merchantToAmountToAccounts.entrySet()) {
            String merchant = entry.getKey();
            for (var amountEntry : entry.getValue().entrySet()) {
                Set<String> accounts = amountEntry.getValue();
                if (accounts.size() > 1) {
                    Map<String, Object> dup = new HashMap<>();
                    dup.put("amount", Double.parseDouble(amountEntry.getKey()));
                    dup.put("merchant", merchant);
                    dup.put("accounts", new ArrayList<>(accounts));
                    duplicates.add(dup);
                }
            }
        }
        return duplicates;
    }
    public List<List<Transaction>> findKSum(int k, double target) {
        return kSumHelper(recentTx, k, target, new HashSet<>());
    }

    private List<List<Transaction>> kSumHelper(List<Transaction> transactions,
                                               int k, double target,
                                               Set<String> usedIds) {
        List<List<Transaction>> results = new ArrayList<>();
        if (k == 2) {
            Map<Double, Transaction> complementMap = new HashMap<>();
            for (Transaction tx : transactions) {
                if (usedIds.contains(tx.id + "")) continue;
                double complement = target - tx.amount;
                if (complementMap.containsKey(complement)) {
                    List<Transaction> pair = Arrays.asList(complementMap.get(complement), tx);
                    results.add(pair);
                }
                complementMap.put(tx.amount, tx);
            }
        } else {
            for (Transaction tx : transactions) {
                if (usedIds.contains(tx.id + "")) continue;
                usedIds.add(tx.id + "");
                List<List<Transaction>> subResults = kSumHelper(transactions, k-1,
                        target - tx.amount, usedIds);
                for (List<Transaction> sub : subResults) {
                    sub.add(tx);
                    results.add(sub);
                }
                usedIds.remove(tx.id + "");
            }
        }
        return results;
    }


    public void addTransaction(Transaction tx) {
        recentTx.removeIf(t -> t.timestamp < tx.timestamp - 3600_000);
        recentTx.add(tx);

        amountToTx.computeIfAbsent(tx.amount, k -> new ArrayList<>()).add(tx);

        merchantToAmountToAccounts
                .computeIfAbsent(tx.merchant, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(tx.amount + "", k -> ConcurrentHashMap.newKeySet())
                .add(tx.account);
    }
    public List<List<Transaction>> findTwoSumTimeWindow(double target) {
        List<Transaction> window = recentTx.stream()
                .filter(tx -> tx.timestamp > System.currentTimeMillis() - 3600_000)
                .toList();
        return findTwoSumInList(window, target);
    }
    private List<List<Transaction>> findTwoSumInList(List<Transaction> txs, double target) {
        List<List<Transaction>> pairs = new ArrayList<>();
        Map<Double, Transaction> seen = new HashMap<>();
        for (Transaction tx : txs) {
            double complement = target - tx.amount;
            if (seen.containsKey(complement)) {
                pairs.add(Arrays.asList(seen.get(complement), tx));
            }
            seen.put(tx.amount, tx);
        }
        return pairs;
    }

    public static void main(String[] args) {
        FraudDetectionSystem system = new FraudDetectionSystem();
        Transaction[] transactions = {
                new Transaction(1, 500, "Store A", "10:00", "acc1"),
                new Transaction(2, 300, "Store B", "10:15", "acc2"),
                new Transaction(3, 200, "Store C", "10:30", "acc3"),
                new Transaction(4, 500, "Store A", "10:45", "acc4") // Duplicate
        };
        for (Transaction tx : transactions) {
            system.addTransaction(tx);
        }
        System.out.println("Two Sum (500): " +
                system.findTwoSum(500)); // [(id:2, id:3)]
        System.out.println("Duplicates: " +
                system.detectDuplicates()); // Store A, amount 500
        System.out.println("3-Sum (1000): " +
                system.findKSum(3, 1000)); // [(1,2,3)]
    }
}

