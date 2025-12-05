
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class ParallelPiEstimator implements PiEstimator {

    private SimulationConfig config;

    //method sign.
    public ParallelPiEstimator(SimulationConfig config) {
        this.config = config;
    }

    @Override
    public double estimatePi(SimulationConfig config) {
        ExecutorService exec = Executors.newFixedThreadPool(config.getNumThreads());
        List<Future<Long>> futures = new ArrayList<>();

        long base = config.getTotalPoints() / config.getNumTasks();
        long rem = config.getTotalPoints() % config.getNumTasks();

        for (int i = 0; i < config.getNumTasks(); i++) {
            final long pointsFortask = (i < rem) ? base + 1 : base;

            Callable<Long> task = () -> {
                long hits = 0L;
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                for (long j = 0; j < pointsFortask; j++) {
                    double x = rnd.nextDouble(-1.0, 1.0);
                    double y = rnd.nextDouble(-1.0, 1.0);
                    if (x * x + y * y <= 1.0) {
                        hits++;
                    }
                }
                return hits;
            };
            futures.add(exec.submit(task));

        }
        long totalHits = 0L;
        for (Future<Long> f : futures) {
            try {
                totalHits += f.get();
            } catch (InterruptedException | ExecutionException e) {
                exec.shutdownNow();
                throw new RuntimeException("Task failed", e);
            }
        }

        exec.shutdown();

        return 4.0 * totalHits / config.getTotalPoints();

    }

}
