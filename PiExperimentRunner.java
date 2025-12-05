public class PiExperimentRunner {

    public void run() {
        long[] totals = {100_000L, 1_000_000L, 10_000_000L};
        int[] threads = {2, 4};

        for (long total : totals) {
            for (int t : threads) {
                SimulationConfig config = SimulationConfig.builder()
                        .totalPoints(total)
                        .numTasks(t * 2)    // for example: 2x tasks per thread
                        .numThreads(t)
                        .build();

                PiEstimator seq = new SequentialPiEstimator(config);
                PiEstimator par = new ParallelPiEstimator(config);

                // sequential
                long sStart = System.nanoTime();
                double sEstimate = seq.estimatePi(config);
                long sTime = System.nanoTime() - sStart;
                double sError = Math.abs(sEstimate - Math.PI);

                // parallel
                long pStart = System.nanoTime();
                double pEstimate = par.estimatePi(config);
                long pTime = System.nanoTime() - pStart;
                double pError = Math.abs(pEstimate - Math.PI);

                System.out.printf("N=%d, threads=%d, tasks=%d -> seq: est=%.6f err=%.6g time=%.3fs | par: est=%.6f err=%.6g time=%.3fs%n",
                        total, t, config.getNumTasks(),
                        sEstimate, sError, sTime / 1e9,
                        pEstimate, pError, pTime / 1e9);
            }
        }
    }

    public static void main(String[] args) {
        new PiExperimentRunner().run();
    }
}
