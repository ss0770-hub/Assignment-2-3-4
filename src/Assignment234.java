import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

class InventorySystem {

    // 🔹 Product stock (O(1) lookup)
    private final ConcurrentHashMap<String, AtomicInteger> stockMap = new ConcurrentHashMap<>();

    // 🔹 Waiting list (FIFO per product)
    private final ConcurrentHashMap<String, ConcurrentLinkedQueue<Integer>> waitingList = new ConcurrentHashMap<>();

    // 🔹 Initialize product
    public void addProduct(String productId, int stock) {
        stockMap.put(productId, new AtomicInteger(stock));
        waitingList.put(productId, new ConcurrentLinkedQueue<>());
    }

    // 🔹 Instant stock check (O(1))
    public int checkStock(String productId) {
        AtomicInteger stock = stockMap.get(productId);
        return (stock == null) ? 0 : stock.get();
    }

    // 🔹 Purchase item (thread-safe, O(1))
    public String purchaseItem(String productId, int userId) {
        AtomicInteger stock = stockMap.get(productId);

        if (stock == null) {
            return "Product not found";
        }

        while (true) {
            int currentStock = stock.get();

            // ✅ Stock available → try atomic decrement
            if (currentStock > 0) {
                if (stock.compareAndSet(currentStock, currentStock - 1)) {
                    return "Success (User " + userId + "), Remaining: " + (currentStock - 1);
                }
            }
            // ❌ Stock finished → add to waiting list
            else {
                ConcurrentLinkedQueue<Integer> queue = waitingList.get(productId);
                queue.add(userId);
                return "Out of stock → User " + userId +
                        " added to waiting list at position #" + queue.size();
            }
        }
    }

    // 🔹 View waiting list
    public void showWaitingList(String productId) {
        Queue<Integer> queue = waitingList.get(productId);
        System.out.println("Waiting List: " + queue);
    }
}

public class Assignment234 {

    public static void main(String[] args) throws InterruptedException {

        InventorySystem system = new InventorySystem();

        String product = "IPHONE15_256GB";

        // 🔹 Add product with 100 units
        system.addProduct(product, 100);

        // 🔹 Check stock
        System.out.println("Stock: " + system.checkStock(product) + " units available");

        // 🔹 Simulate 50,000 concurrent users
        int users = 50000;

        ExecutorService executor = Executors.newFixedThreadPool(50);

        for (int i = 1; i <= users; i++) {
            int userId = i;

            executor.execute(() -> {
                String result = system.purchaseItem(product, userId);
                // Print only few to avoid huge logs
                if (userId <= 105 || userId > 49990) {
                    System.out.println(result);
                }
            });
        }

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);

        // 🔹 Final stock
        System.out.println("\nFinal Stock: " + system.checkStock(product));

        // 🔹 Waiting list preview
        system.showWaitingList(product);
    }
}