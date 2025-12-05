public class SequentialPiEstimator implements PiEstimator {
    private SimulationConfig config;
    //method sign.
    public SequentialPiEstimator(SimulationConfig config) {
        this.config = config;
    }


/* seq imp ignores numThreads and numTasks*/




//random number gen (rng)
    @Override
    public double estimatePi(SimulationConfig config) {
        this.config = config;
        config.validation(); /*validation call*/
        int insideCircle = 0;
        for (int i = 0; i < config.getTotalPoints(); i++) {
            double x = Math.random();
            double y = Math.random();
            if (x * x + y * y <= 1) {
                insideCircle++;
            }
        }
        return 4.0 * insideCircle / config.getTotalPoints();
    }



    
}
