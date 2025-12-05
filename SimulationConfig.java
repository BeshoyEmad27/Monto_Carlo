public class SimulationConfig {
    private final int totalPoints;
    private final int numThreads;
    private final int numTasks;
    private final int numTrials;

    public SimulationConfig(int totalPoints, int numThreads, int numTasks) {
        this(totalPoints, numThreads, numTasks, 1);
    }

    public SimulationConfig(int totalPoints, int numThreads, int numTasks, int numTrials) {
        this.totalPoints = totalPoints;
        this.numThreads = numThreads;
        this.numTasks = numTasks;
        this.numTrials = Math.max(1, numTrials);
    }

    public int getTotalPoints() {
        return totalPoints;
    }

    public int getNumThreads() {
        return numThreads;
    }

    public int getNumTasks() {
        return numTasks;
    }

    public int getNumTrials() {
        return numTrials;
    }

        // validation 
    public void validation() {
        if (getTotalPoints() <= 0) {
            throw new IllegalArgumentException("Total points must be positive.");
        }
        if (getNumTasks() <= 0) {
            throw new IllegalArgumentException("numTasks must be > 0");
        }
        if (getNumThreads() <= 0) {
            throw new IllegalArgumentException("numThreads must be > 0");
        }
        if (getNumTrials() <= 0) {
            throw new IllegalArgumentException("numTrials must be > 0");
        }
     
    }

        public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private long totalPoints = 1_000_000; // reasonable default
        private int numTasks = 4;
        private int numThreads = 4;
        private int numTrials = 1;

        private Builder() {}

        public Builder totalPoints(long totalPoints) {
            this.totalPoints = totalPoints;
            return this;
        }
        public Builder numTasks(int numTasks) {
            this.numTasks = numTasks;
            return this;
        }
        public Builder numThreads(int numThreads) {
            this.numThreads = numThreads;
            return this;
        }
        public Builder numTrials(int numTrials) {
            this.numTrials = numTrials;
            return this;
        }
        public SimulationConfig build() {
            return new SimulationConfig((int) totalPoints, numThreads, numTasks, numTrials);
        }
    }

    
}