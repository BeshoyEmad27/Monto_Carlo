/*
 * PiEstimatorSwingApp.java
 *
 * Single-file Swing GUI for Monte Carlo π Estimator.
 *
 * Expects these classes to exist in your project:
 *   - SimulationConfig(int totalPoints, int numThreads, int numTasks)
 *   - interface PiEstimator { double estimatePi(SimulationConfig config); }
 *   - class SequentialPiEstimator implements PiEstimator
 *   - class ParallelPiEstimator implements PiEstimator
 *
 * Features:
 *  - Manual Run tab (enter params, pick Sequential or Parallel, run background multi-trials)
 *  - Experiments tab (Run all 10 predefined tests, populate results table)
 *  - Scatter / Visual tab (random point scatter plot with live π/error updates)
 *  - Integration Lab tab (extra Monte Carlo solver examples)
 *  - Log / About tab
 *
 * To compile:
 *   javac PiEstimatorSwingApp.java
 * To run:
 *   java PiEstimatorSwingApp
 */

import java.awt.*;
import java.awt.geom.Point2D;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class PiEstimatorSwingApp {

    private JFrame frame;
    private JTextField tfTotal, tfThreads, tfTasks, tfTrials;
    private JRadioButton rbSeq, rbPar;
    private JButton btnRunManual;
    private JButton btnCancelManual;
    private JTextArea taManualLog;
    private JProgressBar manualProgress;
    private ScatterPlotPanel scatterPlotPanel;
    private JTextField tfScatterSamples;
    private JLabel lblScatterPi;
    private JLabel lblScatterError;
    private JLabel lblScatterSamples;

    private JTable resultsTable;
    private DefaultTableModel resultsModel;
    private JButton btnRunAll;
    private JButton btnClearResults;
    private JProgressBar experimentsProgress;
    private JTextArea taLog;
    private JComboBox<IntegrationProblem> cbIntegrationProblem;
    private JTextField tfIntegrationSamples;
    private JTextField tfIntegrationTrials;
    private JTextArea taIntegrationLog;
    private JProgressBar integrationProgress;
    private JButton btnRunIntegration;

    // store results
    private final List<ResultRow> resultRows = Collections.synchronizedList(new ArrayList<>());

    // simple result container
    public static class ResultRow {

        public final int id;
        public final long totalPoints;
        public final int numThreads;
        public final int numTasks;
        public final double piSeq;
        public final double errorSeq;
        public final long timeSeq;
        public final double piPar;
        public final double errorPar;
        public final long timePar;

        public ResultRow(int id, long totalPoints, int numThreads, int numTasks,
                double piSeq, double errorSeq, long timeSeq,
                double piPar, double errorPar, long timePar) {
            this.id = id;
            this.totalPoints = totalPoints;
            this.numThreads = numThreads;
            this.numTasks = numTasks;
            this.piSeq = piSeq;
            this.errorSeq = errorSeq;
            this.timeSeq = timeSeq;
            this.piPar = piPar;
            this.errorPar = errorPar;
            this.timePar = timePar;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new PiEstimatorSwingApp().createAndShowGui();
        });
    }

    private void createAndShowGui() {
        frame = new JFrame("Monte Carlo π Estimator — Swing");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 700);
        frame.setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Manual Run", createManualPanel());
        tabs.addTab("Experiments", createExperimentsPanel());
        tabs.addTab("Scatter / Visual", createVisualizerPanel());
        tabs.addTab("Integration Lab", createIntegrationPanel());
        tabs.addTab("About / Log", createLogPanel());

        frame.add(tabs, BorderLayout.CENTER);
        frame.setVisible(true);
    }

    // ---------- MANUAL RUN TAB ----------
    private JPanel createManualPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(10, 10, 10, 10));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8, 8, 8, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblTotal = new JLabel("Total Points:");
        tfTotal = new JTextField("1000000");
        JLabel lblThreads = new JLabel("Num Threads:");
        tfThreads = new JTextField("4");
        JLabel lblTasks = new JLabel("Num Tasks:");
        tfTasks = new JTextField("8");
        JLabel lblTrials = new JLabel("Trials:");
        tfTrials = new JTextField("1");

        rbSeq = new JRadioButton("Sequential");
        rbPar = new JRadioButton("Parallel");
        ButtonGroup group = new ButtonGroup();
        group.add(rbSeq);
        group.add(rbPar);
        rbSeq.setSelected(true);

        btnRunManual = new JButton("Run");
        btnCancelManual = new JButton("Cancel");
        btnCancelManual.setEnabled(false);

        manualProgress = new JProgressBar();
        manualProgress.setVisible(false);

        taManualLog = new JTextArea(8, 40);
        taManualLog.setEditable(false);
        taManualLog.setMargin(new Insets(6, 6, 6, 6));

        // layout
        gc.gridx = 0;
        gc.gridy = 0;
        form.add(lblTotal, gc);
        gc.gridx = 1;
        form.add(tfTotal, gc);
        gc.gridx = 0;
        gc.gridy = 1;
        form.add(lblThreads, gc);
        gc.gridx = 1;
        form.add(tfThreads, gc);
        gc.gridx = 0;
        gc.gridy = 2;
        form.add(lblTasks, gc);
        gc.gridx = 1;
        form.add(tfTasks, gc);
        gc.gridx = 0;
        gc.gridy = 3;
        form.add(lblTrials, gc);
        gc.gridx = 1;
        form.add(tfTrials, gc);
        gc.gridx = 0;
        gc.gridy = 4;
        form.add(new JLabel("Estimator:"), gc);
        JPanel radioPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        radioPanel.add(rbSeq);
        radioPanel.add(rbPar);
        gc.gridx = 1;
        form.add(radioPanel, gc);

        gc.gridx = 0;
        gc.gridy = 5;
        form.add(btnRunManual, gc);
        gc.gridx = 1;
        form.add(btnCancelManual, gc);

        gc.gridx = 0;
        gc.gridy = 6;
        gc.gridwidth = 2;
        form.add(manualProgress, gc);
        gc.gridx = 0;
        gc.gridy = 7;
        gc.gridwidth = 2;
        form.add(new JLabel("Output:"), gc);
        gc.gridx = 0;
        gc.gridy = 8;
        gc.gridwidth = 2;
        form.add(new JScrollPane(taManualLog), gc);

        panel.add(form, BorderLayout.NORTH);

        // event handlers
        btnRunManual.addActionListener(e -> startManualRun());
        btnCancelManual.addActionListener(e -> cancelManualRun());

        return panel;
    }

    private SwingWorker<Void, String> manualWorker;
    private SwingWorker<Void, String> integrationWorker;

    private void startManualRun() {
        btnRunManual.setEnabled(false);
        btnCancelManual.setEnabled(true);
        taManualLog.setText("");

        int total;
        int threads;
        int tasks;
        int trials;
        try {
            total = Integer.parseInt(tfTotal.getText().trim());
            threads = Integer.parseInt(tfThreads.getText().trim());
            tasks = Integer.parseInt(tfTasks.getText().trim());
            trials = Integer.parseInt(tfTrials.getText().trim());
            if (total <= 0 || threads <= 0 || tasks <= 0 || trials <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(frame, "Please enter valid positive integers.", "Input Error", JOptionPane.ERROR_MESSAGE);
            resetManualControls();
            return;
        }

        SimulationConfig config;
        try {
            config = new SimulationConfig(total, threads, tasks, trials);
        } catch (IllegalArgumentException iae) {
            JOptionPane.showMessageDialog(frame, "Configuration error: " + iae.getMessage(), "Config Error", JOptionPane.ERROR_MESSAGE);
            resetManualControls();
            return;
        }

        prepareManualProgress(trials);

        PiEstimator estimator = rbSeq.isSelected() ? new SequentialPiEstimator(config) : new ParallelPiEstimator(config);

        manualWorker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                publish("Starting simulation... (" + trials + " trial" + (trials > 1 ? "s" : "") + ")");
                double sumPi = 0.0;
                double sumErr = 0.0;

                for (int trialIndex = 1; trialIndex <= trials; trialIndex++) {
                    if (isCancelled()) {
                        break;
                    }
                    long start = System.currentTimeMillis();
                    double pi;
                    try {
                        pi = estimator.estimatePi(config);
                    } catch (Exception ex) {
                        publish("Trial " + trialIndex + " failed: " + ex.getMessage());
                        throw ex;
                    }
                    long end = System.currentTimeMillis();
                    double error = Math.abs(Math.PI - pi);
                    sumPi += pi;
                    sumErr += error;

                    publish(String.format(Locale.US, "Trial %d/%d -> π=%.6f | error=%.8f | %d ms",
                            trialIndex, trials, pi, error, (end - start)));

                    updateManualProgressBar(trials, trialIndex);
                    updateScatterVisualization(total, pi, error);
                }

                if (!isCancelled()) {
                    double avgPi = sumPi / trials;
                    double avgErr = sumErr / trials;
                    publish(String.format(Locale.US, "Average over %d trial(s): π=%.6f | error=%.8f",
                            trials, avgPi, avgErr));
                }
                return null;
            }

            @Override
            protected void process(List<String> chunks) {
                for (String s : chunks) {
                    taManualLog.append(s + "\n");
                }
            }

            @Override
            protected void done() {
                try {
                    get(); // will throw if doInBackground threw
                } catch (InterruptedException | ExecutionException ex) {
                    taManualLog.append("Error: " + ex.getCause().getMessage() + "\n");
                } finally {
                    resetManualControls();
                }
            }
        };

        manualWorker.execute();
    }

    private void cancelManualRun() {
        if (manualWorker != null && !manualWorker.isDone()) {
            manualWorker.cancel(true);
            taManualLog.append("Cancellation requested.\n");
        }
    }

    private void prepareManualProgress(int trials) {
        manualProgress.setVisible(true);
        if (trials > 1) {
            manualProgress.setIndeterminate(false);
            manualProgress.setMaximum(trials);
            manualProgress.setValue(0);
            manualProgress.setStringPainted(true);
            manualProgress.setString("0/" + trials);
        } else {
            manualProgress.setIndeterminate(true);
            manualProgress.setStringPainted(false);
        }
    }

    private void updateManualProgressBar(int totalTrials, int completed) {
        if (totalTrials <= 1) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            manualProgress.setValue(completed);
            manualProgress.setString(completed + "/" + totalTrials);
        });
    }

    private void updateScatterVisualization(int totalPoints, double piEstimate, double error) {
        if (scatterPlotPanel == null) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            int requested = getScatterSampleRequest();
            int sampleSize = Math.max(1, requested);
            if (totalPoints > 0) {
                sampleSize = Math.min(sampleSize, Math.max(1, totalPoints));
            }
            double visualPi = scatterPlotPanel.generateSamples(sampleSize);
            lblScatterSamples.setText(String.format(Locale.US, "Samples plotted: %d (visual π≈%.5f)", sampleSize, visualPi));
            lblScatterPi.setText(String.format(Locale.US, "Last trial π: %.6f", piEstimate));
            lblScatterError.setText(String.format(Locale.US, "Last trial error: %.8f", error));
        });
    }

    private void regenerateScatterOnly() {
        if (scatterPlotPanel == null) {
            return;
        }
        int sampleSize = getScatterSampleRequest();
        double visualPi = scatterPlotPanel.generateSamples(sampleSize);
        lblScatterSamples.setText(String.format(Locale.US, "Samples plotted: %d (visual π≈%.5f)", sampleSize, visualPi));
    }

    private int getScatterSampleRequest() {
        if (tfScatterSamples == null) {
            return 1000;
        }
        try {
            int value = Integer.parseInt(tfScatterSamples.getText().trim());
            return Math.max(100, value);
        } catch (NumberFormatException ex) {
            return 1000;
        }
    }

    private void resetManualControls() {
        btnRunManual.setEnabled(true);
        btnCancelManual.setEnabled(false);
        manualProgress.setVisible(false);
        manualProgress.setIndeterminate(false);
        manualProgress.setString(null);
        manualProgress.setStringPainted(false);
        manualProgress.setValue(0);
    }

    // ---------- EXPERIMENTS TAB ----------
    private JPanel createExperimentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));

        btnRunAll = new JButton("Run All 10 Test Cases");
        btnClearResults = new JButton("Clear Results");
        experimentsProgress = new JProgressBar(0, 10);
        experimentsProgress.setStringPainted(true);
        experimentsProgress.setVisible(false);

        top.add(btnRunAll);
        top.add(btnClearResults);
        top.add(experimentsProgress);

        panel.add(top, BorderLayout.NORTH);

        // results table
        String[] cols = {"ID", "N", "Threads", "Tasks", "Seq π", "Seq Err", "Seq ms", "Par π", "Par Err", "Par ms"};
        resultsModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        resultsTable = new JTable(resultsModel);
        panel.add(new JScrollPane(resultsTable), BorderLayout.CENTER);

        taLog = new JTextArea(6, 80);
        taLog.setEditable(false);
        panel.add(new JScrollPane(taLog), BorderLayout.SOUTH);

        btnRunAll.addActionListener(e -> runAllExperiments());
        btnClearResults.addActionListener(e -> {
            resultsModel.setRowCount(0);
            resultRows.clear();
        });

        return panel;
    }

    // ---------- SCATTER / VISUAL TAB ----------
    private JPanel createVisualizerPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        controls.add(new JLabel("Points to draw:"));
        tfScatterSamples = new JTextField("2000", 6);
        JButton btnScatterGenerate = new JButton("Generate Points");
        JButton btnScatterClear = new JButton("Clear");
        controls.add(tfScatterSamples);
        controls.add(btnScatterGenerate);
        controls.add(btnScatterClear);
        panel.add(controls, BorderLayout.NORTH);

        scatterPlotPanel = new ScatterPlotPanel();
        panel.add(scatterPlotPanel, BorderLayout.CENTER);

        JPanel stats = new JPanel(new GridLayout(3, 1, 6, 6));
        lblScatterPi = new JLabel("Last trial π: —");
        lblScatterError = new JLabel("Last trial error: —");
        lblScatterSamples = new JLabel("Samples plotted: 0");
        stats.add(lblScatterPi);
        stats.add(lblScatterError);
        stats.add(lblScatterSamples);
        panel.add(stats, BorderLayout.SOUTH);

        btnScatterGenerate.addActionListener(e -> regenerateScatterOnly());
        btnScatterClear.addActionListener(e -> {
            scatterPlotPanel.clearSamples();
            lblScatterSamples.setText("Samples plotted: 0");
        });

        return panel;
    }

    private SwingWorker<Void, String> experimentsWorker;

    // Prepare the 10 test cases
    private List<SimulationConfig> make10TestCases() {
        List<SimulationConfig> list = new ArrayList<>();
        list.add(new SimulationConfig(10_000, 1, 2));        // 1
        list.add(new SimulationConfig(10_000, 4, 8));        // 2
        list.add(new SimulationConfig(100_000, 1, 4));       // 3
        list.add(new SimulationConfig(100_000, 4, 20));      // 4
        list.add(new SimulationConfig(100_000, 4, 100));     // 5
        list.add(new SimulationConfig(1_000_000, 1, 10));    // 6
        list.add(new SimulationConfig(1_000_000, 4, 20));    // 7
        list.add(new SimulationConfig(1_000_000, 8, 40));    // 8
        list.add(new SimulationConfig(10_000_000, 1, 10));   // 9
        list.add(new SimulationConfig(10_000_000, 8, 160));  // 10
        return list;
    }

    private void runAllExperiments() {
        btnRunAll.setEnabled(false);
        experimentsProgress.setValue(0);
        experimentsProgress.setVisible(true);
        taLog.setText("");

        List<SimulationConfig> tests = make10TestCases();
        resultRows.clear();
        resultsModel.setRowCount(0);

        experimentsWorker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                // Create estimators with a dummy config (they will use the config passed to estimatePi)
                SimulationConfig dummyConfig = new SimulationConfig(1000, 1, 1);
                PiEstimator seq = new SequentialPiEstimator(dummyConfig);
                PiEstimator par = new ParallelPiEstimator(dummyConfig);

                int idx = 1;
                for (SimulationConfig cfg : tests) {
                    if (isCancelled()) {
                        break;
                    }
                    publish("Running test " + idx + " (N=" + cfg.getTotalPoints() + ", threads=" + cfg.getNumThreads() + ", tasks=" + cfg.getNumTasks() + ")");
                    long sStart = System.currentTimeMillis();
                    double sPi = seq.estimatePi(cfg);
                    long sEnd = System.currentTimeMillis();
                    double sErr = Math.abs(Math.PI - sPi);
                    long sTime = sEnd - sStart;

                    long pStart = System.currentTimeMillis();
                    double pPi = par.estimatePi(cfg);
                    long pEnd = System.currentTimeMillis();
                    double pErr = Math.abs(Math.PI - pPi);
                    long pTime = pEnd - pStart;

                    ResultRow row = new ResultRow(idx, cfg.getTotalPoints(), cfg.getNumThreads(), cfg.getNumTasks(),
                            sPi, sErr, sTime, pPi, pErr, pTime);
                    resultRows.add(row);
                    publish("Completed test " + idx + " (seq ms=" + sTime + ", par ms=" + pTime + ")");
                    setProgress(idx);
                    idx++;
                }
                return null;
            }

            @Override
            protected void process(List<String> chunks) {
                for (String msg : chunks) {
                    taLog.append(msg + "\n");
                }
            }

            @Override
            protected void done() {
                try {
                    get(); // propagate exceptions if any
                    // populate table
                    for (ResultRow r : resultRows) {
                        resultsModel.addRow(new Object[]{
                            r.id,
                            r.totalPoints,
                            r.numThreads,
                            r.numTasks,
                            String.format("%.6f", r.piSeq),
                            String.format("%.6f", r.errorSeq),
                            r.timeSeq,
                            String.format("%.6f", r.piPar),
                            String.format("%.6f", r.errorPar),
                            r.timePar
                        });
                    }
                    taLog.append("All tests completed.\n");
                } catch (InterruptedException | ExecutionException ex) {
                    taLog.append("Experiments failed: " + ex.getCause().getMessage() + "\n");
                } finally {
                    btnRunAll.setEnabled(true);
                    experimentsProgress.setVisible(false);
                    experimentsProgress.setValue(0);
                }
            }
        };

        // bind progress
        experimentsWorker.addPropertyChangeListener(evt -> {
            if ("progress".equals(evt.getPropertyName())) {
                experimentsProgress.setValue((Integer) evt.getNewValue());
            }
            if ("state".equals(evt.getPropertyName())) {
                if (evt.getNewValue() == SwingWorker.StateValue.STARTED) {
                    experimentsProgress.setString("Running...");
                } else if (evt.getNewValue() == SwingWorker.StateValue.DONE) {
                    experimentsProgress.setString("Done");
                }
            }
        });

        experimentsWorker.execute();
    }

    // ---------- INTEGRATION LAB ----------
    private JPanel createIntegrationPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8, 8, 8, 8);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        cbIntegrationProblem = new JComboBox<>(IntegrationProblem.values());
        tfIntegrationSamples = new JTextField("200000", 10);
        tfIntegrationTrials = new JTextField("10", 6);
        btnRunIntegration = new JButton("Run Monte Carlo");
        integrationProgress = new JProgressBar();
        integrationProgress.setVisible(false);
        integrationProgress.setStringPainted(true);

        gc.gridx = 0;
        gc.gridy = 0;
        form.add(new JLabel("Problem:"), gc);
        gc.gridx = 1;
        form.add(cbIntegrationProblem, gc);

        gc.gridx = 0;
        gc.gridy = 1;
        form.add(new JLabel("Samples / trial:"), gc);
        gc.gridx = 1;
        form.add(tfIntegrationSamples, gc);

        gc.gridx = 0;
        gc.gridy = 2;
        form.add(new JLabel("Trials:"), gc);
        gc.gridx = 1;
        form.add(tfIntegrationTrials, gc);

        gc.gridx = 0;
        gc.gridy = 3;
        form.add(btnRunIntegration, gc);
        gc.gridx = 1;
        form.add(integrationProgress, gc);

        panel.add(form, BorderLayout.NORTH);

        taIntegrationLog = new JTextArea(10, 80);
        taIntegrationLog.setEditable(false);
        panel.add(new JScrollPane(taIntegrationLog), BorderLayout.CENTER);

        btnRunIntegration.addActionListener(e -> startIntegrationTrials());

        return panel;
    }

    private void startIntegrationTrials() {
        if (integrationWorker != null && !integrationWorker.isDone()) {
            return;
        }
        int samples;
        int trials;
        try {
            samples = Integer.parseInt(tfIntegrationSamples.getText().trim());
            trials = Integer.parseInt(tfIntegrationTrials.getText().trim());
            if (samples <= 0 || trials <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(frame, "Please enter positive integers for samples/trials.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        IntegrationProblem problem = (IntegrationProblem) cbIntegrationProblem.getSelectedItem();
        taIntegrationLog.setText("");
        btnRunIntegration.setEnabled(false);
        integrationProgress.setVisible(true);
        if (trials > 1) {
            integrationProgress.setIndeterminate(false);
            integrationProgress.setMaximum(trials);
            integrationProgress.setValue(0);
            integrationProgress.setString("0/" + trials);
        } else {
            integrationProgress.setIndeterminate(true);
            integrationProgress.setString("Running...");
        }

        integrationWorker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                double sumEstimate = 0.0;
                for (int i = 1; i <= trials; i++) {
                    if (isCancelled()) {
                        break;
                    }
                    long start = System.currentTimeMillis();
                    double estimate = problem.runTrial(samples);
                    long elapsed = System.currentTimeMillis() - start;
                    double err = problem.error(estimate);
                    sumEstimate += estimate;
                    publish(String.format(Locale.US, "Trial %d/%d -> estimate=%.6f | error=%.8f | %d ms",
                            i, trials, estimate, err, elapsed));
                    updateIntegrationProgress(trials, i);
                }
                if (!isCancelled()) {
                    double avg = sumEstimate / trials;
                    publish(String.format(Locale.US, "Average estimate=%.6f | error=%.8f (exact=%.6f)",
                            avg, problem.error(avg), problem.getExactValue()));
                }
                return null;
            }

            @Override
            protected void process(List<String> chunks) {
                for (String msg : chunks) {
                    taIntegrationLog.append(msg + "\n");
                }
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException | ExecutionException ex) {
                    taIntegrationLog.append("Integration failed: " + ex.getCause().getMessage() + "\n");
                } finally {
                    integrationProgress.setVisible(false);
                    integrationProgress.setIndeterminate(false);
                    integrationProgress.setString(null);
                    btnRunIntegration.setEnabled(true);
                }
            }
        };

        integrationWorker.execute();
    }

    private void updateIntegrationProgress(int trials, int completed) {
        if (trials <= 1) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            integrationProgress.setValue(completed);
            integrationProgress.setString(completed + "/" + trials);
        });
    }

    private enum IntegrationProblem {
        SINE_AREA("Integral sin(x) on [0, π] (exact = 2.0)", 2.0) {
            @Override
            double runTrial(int samples) {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                double sum = 0.0;
                for (int i = 0; i < samples; i++) {
                    double x = rnd.nextDouble() * Math.PI;
                    sum += Math.sin(x);
                }
                return Math.PI * (sum / samples);
            }
        },
        GAUSSIAN_INTEGRAL("Integral exp(-x^2) on [0, 1] (~0.746824)", 0.7468241328124271) {
            @Override
            double runTrial(int samples) {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                double sum = 0.0;
                for (int i = 0; i < samples; i++) {
                    double x = rnd.nextDouble();
                    sum += Math.exp(-x * x);
                }
                return sum / samples;
            }
        };

        private final String label;
        private final double exactValue;

        IntegrationProblem(String label, double exactValue) {
            this.label = label;
            this.exactValue = exactValue;
        }

        abstract double runTrial(int samples);

        double error(double estimate) {
            return Math.abs(exactValue - estimate);
        }

        double getExactValue() {
            return exactValue;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // ---------- ABOUT / LOG TAB ----------
    private JPanel createLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JTextArea about = new JTextArea();
        about.setEditable(false);
        about.setText(
                "Monte Carlo π Estimator — Swing GUI\n\n" +
                "Tabs:\n" +
                " • Manual Run — configure estimators, run multiple trials, see live metrics\n" +
                " • Experiments — executes 10 canned benchmark configurations\n" +
                " • Scatter / Visual — watch dart throws and compare π/error updates\n" +
                " • Integration Lab — bonus Monte Carlo integrations (sin, Gaussian)\n" +
                " • About / Log — this screen\n\n" +
                "Large simulations (10M+ points) may take time. Be patient!\n");
        about.setMargin(new Insets(8, 8, 8, 8));

        panel.add(new JScrollPane(about), BorderLayout.CENTER);
        return panel;
    }

    // ---------- SCATTER PANEL ----------
    private static class ScatterPlotPanel extends JPanel {
        private final List<Point2D.Float> inside = new ArrayList<>();
        private final List<Point2D.Float> outside = new ArrayList<>();

        ScatterPlotPanel() {
            setPreferredSize(new Dimension(640, 420));
            setBackground(Color.WHITE);
        }

        double generateSamples(int sampleSize) {
            inside.clear();
            outside.clear();
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            int insideCount = 0;
            for (int i = 0; i < sampleSize; i++) {
                float x = rnd.nextFloat() * 2f - 1f;
                float y = rnd.nextFloat() * 2f - 1f;
                if (x * x + y * y <= 1f) {
                    inside.add(new Point2D.Float(x, y));
                    insideCount++;
                } else {
                    outside.add(new Point2D.Float(x, y));
                }
            }
            repaint();
            return sampleSize == 0 ? 0.0 : 4.0 * insideCount / sampleSize;
        }

        void clearSamples() {
            inside.clear();
            outside.clear();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(getWidth(), getHeight()) - 40;
            size = Math.max(60, size);
            int offsetX = (getWidth() - size) / 2;
            int offsetY = (getHeight() - size) / 2;

            g2.setColor(new Color(235, 235, 235));
            g2.fillOval(offsetX, offsetY, size, size);
            g2.setColor(Color.GRAY);
            g2.drawOval(offsetX, offsetY, size, size);

            drawPoints(g2, outside, offsetX, offsetY, size, new Color(220, 70, 70));
            drawPoints(g2, inside, offsetX, offsetY, size, new Color(60, 160, 90));
            g2.dispose();
        }

        private void drawPoints(Graphics2D g2, List<Point2D.Float> points, int offsetX, int offsetY, int size, Color color) {
            g2.setColor(color);
            for (Point2D.Float p : points) {
                int px = offsetX + Math.round((p.x + 1f) * 0.5f * size);
                int py = offsetY + Math.round((1f - (p.y + 1f) * 0.5f) * size);
                g2.fillOval(px - 2, py - 2, 4, 4);
            }
        }
    }

}
