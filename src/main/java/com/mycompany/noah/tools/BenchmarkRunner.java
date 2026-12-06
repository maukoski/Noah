package com.mycompany.noah.tools;

import com.mycompany.noah.core.Agent;
import com.mycompany.noah.core.Individual;
import com.mycompany.noah.core.selection.BoltzmannSelection;
import com.mycompany.noah.core.selection.ProbabilisticTournamentSelection;
import com.mycompany.noah.core.selection.RankingSelection;
import com.mycompany.noah.core.selection.RouletteSelection;
import com.mycompany.noah.core.selection.SelectionStrategy;
import com.mycompany.noah.core.selection.StochasticUniversalSamplingSelection;
import com.mycompany.noah.core.selection.TournamentSelection;
import com.mycompany.noah.core.selection.TruncationSelection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Benchmarks the seven built-in parent selection strategies.
 *
 * <p>
 * The paired benchmark generates one initial population per repetition. Each
 * strategy receives an independent copy of that population and starts with a
 * newly constructed selection strategy.</p>
 *
 * @author MAUKOSKI, W. X.
 */
public class BenchmarkRunner {

    /**
     * Creates a benchmark runner.
     */
    public BenchmarkRunner() {
    }

    /**
     * Result of running one selection strategy in one repetition.
     *
     * @param repetition repetition number, starting at one
     * @param strategy selection strategy class name
     * @param bestFitness best fitness observed during the run
     * @param bestGeneration generation in which that fitness was first observed
     * @param absoluteError absolute difference from the reference fitness
     * @param success whether the absolute error was within the tolerance
     */
    public record TrialResult(
            int repetition,
            String strategy,
            double bestFitness,
            int bestGeneration,
            double absoluteError,
            boolean success
            ) {

    }

    /**
     * Runs all seven strategies on matched starting populations.
     *
     * <p>
     * For each repetition, the individual factory creates a new initial
     * population. The copier must return a new individual with the same
     * genotype, fitness and configuration as the original. Mutable genotype
     * data must be copied so that the strategies can evolve independently.</p>
     *
     * <p>
     * Generation zero is the initial population. The success criterion is
     * evaluated after the generation budget has been used.</p>
     *
     * @param <T> concrete individual type
     * @param individualFactory creates a fresh individual
     * @param copyIndividual creates an independent copy of an individual
     * @param populationSize number of individuals in each population
     * @param generations number of generations to produce
     * @param parents selection size passed to the agent
     * @param repetitions number of initial populations to generate
     * @param mode optimization mode defined by {@link Agent}
     * @param referenceFitness target fitness for the problem
     * @param tolerance maximum absolute error counted as success
     * @param tournamentSize number of tournament participants
     * @param truncationPercent elite percentage used by truncation selection
     * @param tournamentProbability probability used by probabilistic tournament
     * @param initialTemperature initial temperature for Boltzmann selection
     * @return results in repetition and strategy execution order
     */
    public static <T extends Individual<?>> List<TrialResult> evaluatePaired(
            Supplier<T> individualFactory,
            UnaryOperator<T> copyIndividual,
            int populationSize,
            int generations,
            int parents,
            int repetitions,
            String mode,
            double referenceFitness,
            double tolerance,
            int tournamentSize,
            int truncationPercent,
            double tournamentProbability,
            double initialTemperature) {

        Objects.requireNonNull(individualFactory, "individualFactory");
        Objects.requireNonNull(copyIndividual, "copyIndividual");

        if (repetitions < 1 || populationSize < 1 || generations < 0) {
            throw new IllegalArgumentException(
                    "Expected positive repetition and population counts "
                    + "and a nonnegative generation count.");
        }

        if (!Agent.MINIMIZATION.equals(mode)
                && !Agent.MAXIMIZATION.equals(mode)) {
            throw new IllegalArgumentException(
                    "Unknown optimization mode: " + mode);
        }

        if (!Double.isFinite(referenceFitness)
                || !Double.isFinite(tolerance)
                || tolerance < 0.0) {
            throw new IllegalArgumentException(
                    "Expected a finite reference fitness "
                    + "and a finite, nonnegative tolerance.");
        }

        List<Supplier<SelectionStrategy>> strategies = strategyFactories(
                tournamentSize,
                truncationPercent,
                tournamentProbability,
                initialTemperature
        );

        List<TrialResult> results = new ArrayList<>();

        for (int index = 0; index < repetitions; index++) {
            int repetition = index + 1;

            // Generate the starting individuals once for this repetition.
            List<T> initialPopulation = new ArrayList<>(populationSize);

            for (int i = 0; i < populationSize; i++) {
                T individual = Objects.requireNonNull(
                        individualFactory.get(),
                        "The individual factory returned null.");
                initialPopulation.add(individual);
            }

            for (Supplier<SelectionStrategy> factory : strategies) {
                // A new instance also resets strategy-specific state.
                SelectionStrategy strategy = factory.get();

                Individual<?>[] population = new Individual<?>[populationSize];

                for (int i = 0; i < populationSize; i++) {
                    T original = initialPopulation.get(i);
                    T copy = Objects.requireNonNull(
                            copyIndividual.apply(original),
                            "The individual copier returned null.");

                    if (copy == original) {
                        throw new IllegalArgumentException(
                                "The copier returned the original individual "
                                + "at population index " + i);
                    }

                    population[i] = copy;
                }

                Agent<T> agent = new Agent<>(
                        populationSize,
                        generations,
                        parents,
                        strategy,
                        population
                );

                agent.run(mode, strategy);

                double bestFitness = agent.getBest().getIndividual().getFitness();
                int bestGeneration = agent.getBest().getGeneration();

                // Also examine the last population for Agent versions that
                // update the best before producing the next generation.
                // Strict comparison preserves the first generation on ties.
                for (Individual<?> individual : agent.getPopulation()) {
                    double fitness = individual.getFitness();
                    boolean improved = Agent.MINIMIZATION.equals(mode)
                            ? fitness < bestFitness
                            : fitness > bestFitness;

                    if (improved) {
                        bestFitness = fitness;
                        bestGeneration = generations;
                    }
                }

                double absoluteError = Math.abs(bestFitness - referenceFitness);

                TrialResult result = new TrialResult(
                        repetition,
                        strategy.getClass().getSimpleName(),
                        bestFitness,
                        bestGeneration,
                        absoluteError,
                        absoluteError <= tolerance
                );

                results.add(result);

                System.out.printf(
                        Locale.ROOT,
                        "Run %d | %s | best=%.12g | generation=%d"
                        + " | error=%.12g | success=%b%n",
                        result.repetition(),
                        result.strategy(),
                        result.bestFitness(),
                        result.bestGeneration(),
                        result.absoluteError(),
                        result.success()
                );
            }
        }

        return List.copyOf(results);
    }

    /**
     * Supplies a new selection strategy every time a factory is called.
     */
    private static List<Supplier<SelectionStrategy>> strategyFactories(
            int tournamentSize,
            int truncationPercent,
            double tournamentProbability,
            double initialTemperature) {

        return List.of(
                RouletteSelection::new,
                RankingSelection::new,
                () -> new TournamentSelection(tournamentSize),
                () -> new TruncationSelection(truncationPercent),
                StochasticUniversalSamplingSelection::new,
                () -> new ProbabilisticTournamentSelection(
                        tournamentSize, tournamentProbability),
                () -> new BoltzmannSelection(initialTemperature)
        );
    }

    /**
     * Runs the original benchmark, generating a fresh population for each
     * strategy and trial and printing error and generation statistics.
     *
     * @param a agent supplying the individual factory and run configuration
     * @param perfectFitness reference fitness used in error calculations
     * @param epoch number of trials per strategy
     * @param optimizationMode optimization mode defined by {@link Agent}
     * @param tournamentSize number of tournament participants
     * @param trunc elite percentage used by truncation selection
     * @param probab probability used by probabilistic tournament
     * @param initialTemperature initial temperature for Boltzmann selection
     */
    public static void evaluation(
            Agent<?> a,
            double perfectFitness,
            int epoch,
            String optimizationMode,
            int tournamentSize,
            int trunc,
            double probab,
            double initialTemperature) {

        // Preserve the labels printed by the original benchmark.
        String[] labels = {
            "ROULETTE",
            "RANKING",
            "TOURNAMENT",
            "Truncation",
            "Stocastic",
            "PROBABILISTIC TOURNAMENT",
            "BOLTZMAN"
        };

        List<Supplier<SelectionStrategy>> strategies = strategyFactories(
                tournamentSize, trunc, probab, initialTemperature);

        for (int i = 0; i < strategies.size(); i++) {
            runOriginalEvaluation(
                    a,
                    strategies.get(i).get(),
                    labels[i],
                    perfectFitness,
                    epoch,
                    optimizationMode
            );
        }
    }

    /**
     * Runs the original sequence of trials for one strategy.
     */
    private static void runOriginalEvaluation(
            Agent<?> configuration,
            SelectionStrategy strategy,
            String label,
            double perfectFitness,
            int repetitions,
            String mode) {

        double[] errors = new double[repetitions];
        int[] generations = new int[repetitions];

        for (int i = 0; i < repetitions; i++) {
            int populationSize = configuration.getPopulationSize();
            Individual<?>[] population = new Individual<?>[populationSize];

            for (int j = 0; j < populationSize; j++) {
                population[j] = configuration.getIndividualSupplier().get();
            }

            Agent<?> agent = new Agent<>(
                    populationSize,
                    configuration.getEpoch(),
                    configuration.getSizeSelection(),
                    strategy,
                    population
            );

            agent.run(mode, strategy);

            double bestFitness = agent.getBest().getIndividual().getFitness();
            errors[i] = Math.abs(bestFitness - perfectFitness);
            generations[i] = agent.getBest().getGeneration();

            System.out.printf(
                    "Epoch: %d  generation: %d  Fitness: %f  Error: %f%n",
                    i + 1, generations[i], bestFitness, errors[i]
            );
        }

        showStats(label, errors, generations);
    }

    /**
     * Prints the original error and generation summary.
     */
    private static void showStats(
            String methodName,
            double[] errors,
            int[] generations) {

        double averageError = Arrays.stream(errors).average().orElse(0.0);
        double[] generationValues = Arrays.stream(generations)
                .asDoubleStream()
                .toArray();
        double averageGeneration = Arrays.stream(generationValues)
                .average()
                .orElse(0.0);

        System.out.println(
                "=====================================================================");
        System.out.println(">>> Statistics for " + methodName + " <<<");

        System.out.printf(
                "Average Error:      %.6f ± %.6f%n",
                averageError,
                sampleStandardDeviation(errors, averageError)
        );

        System.out.printf(
                "Average Generation: %.2f ± %.2f%n",
                averageGeneration,
                sampleStandardDeviation(generationValues, averageGeneration)
        );

        System.out.println(
                "=====================================================================");
    }

    /**
     * Calculates the sample standard deviation.
     */
    private static double sampleStandardDeviation(
            double[] values,
            double mean) {

        double sumOfSquares = 0.0;

        for (double value : values) {
            double difference = value - mean;
            sumOfSquares += difference * difference;
        }

        return Math.sqrt(sumOfSquares / (values.length - 1));
    }

    /**
     * Evaluates one selection strategy on one benchmark problem and prints the
     * individual results and their summary.
     *
     * <p>
     * Each repetition starts with a freshly generated population and a new
     * selection strategy instance. A run succeeds when its absolute error is
     * less than or equal to the supplied tolerance.</p>
     *
     * @param <T> concrete individual type
     * @param problemName name displayed in the console
     * @param individualFactory creates a fresh individual for the problem
     * @param strategyFactory creates a fresh strategy instance for each run
     * @param populationSize number of individuals per population
     * @param generations number of generations to produce
     * @param selectionSize selection size passed to the agent
     * @param repetitions number of independent runs
     * @param mode optimization mode defined by Agent
     * @param referenceFitness objective value used to calculate the error
     * @param tolerance maximum absolute error accepted as success
     * @return one result per repetition, in execution order
     */
    public static <T extends Individual<?>> List<TrialResult> evaluateProblem(
            String problemName,
            Supplier<T> individualFactory,
            Supplier<SelectionStrategy> strategyFactory,
            int populationSize,
            int generations,
            int selectionSize,
            int repetitions,
            String mode,
            double referenceFitness,
            double tolerance) {

        Objects.requireNonNull(problemName, "problemName");
        Objects.requireNonNull(individualFactory, "individualFactory");
        Objects.requireNonNull(strategyFactory, "strategyFactory");

        if (populationSize < 1 || generations < 0 || repetitions < 1) {
            throw new IllegalArgumentException(
                    "Expected a positive population size and repetition count "
                    + "and a nonnegative generation count.");
        }

        boolean minimize = Agent.MINIMIZATION.equals(mode);
        if (!minimize && !Agent.MAXIMIZATION.equals(mode)) {
            throw new IllegalArgumentException("Unknown optimization mode: " + mode);
        }

        if (!Double.isFinite(referenceFitness)
                || !Double.isFinite(tolerance)
                || tolerance < 0.0) {
            throw new IllegalArgumentException(
                    "Expected a finite reference fitness and a finite, "
                    + "nonnegative tolerance.");
        }

        List<TrialResult> results = new ArrayList<>();
        double[] fitnessValues = new double[repetitions];
        int successes = 0;

        System.out.printf(
                Locale.ROOT,
                "%n%s | mode=%s | population=%d | generations=%d"
                + " | selection size=%d | repetitions=%d%n"
                + "Reference fitness=%.12g | absolute tolerance=%.12g%n",
                problemName, mode, populationSize, generations,
                selectionSize, repetitions, referenceFitness, tolerance
        );

        for (int index = 0; index < repetitions; index++) {
            SelectionStrategy strategy = Objects.requireNonNull(
                    strategyFactory.get(), "The strategy factory returned null.");

            Agent<T> agent = new Agent<>(
                    individualFactory::get, populationSize, generations, selectionSize);

            agent.run(mode, strategy);

            double bestFitness = agent.getBest().getIndividual().getFitness();
            int bestGeneration = agent.getBest().getGeneration();

            // Also covers Agent versions that record the best before reproduction.
            for (Individual<?> individual : agent.getPopulation()) {
                double fitness = individual.getFitness();
                boolean improved = minimize
                        ? fitness < bestFitness
                        : fitness > bestFitness;

                if (improved) {
                    bestFitness = fitness;
                    bestGeneration = generations;
                }
            }

            double error = Math.abs(bestFitness - referenceFitness);
            boolean success = error <= tolerance;

            TrialResult result = new TrialResult(
                    index + 1,
                    strategy.getClass().getSimpleName(),
                    bestFitness,
                    bestGeneration,
                    error,
                    success
            );

            results.add(result);
            fitnessValues[index] = bestFitness;

            if (success) {
                successes++;
            }

            System.out.printf(
                    Locale.ROOT,
                    "Run %d | %s | best=%.12g | generation=%d"
                    + " | error=%.12g | success=%b%n",
                    result.repetition(), result.strategy(), result.bestFitness(),
                    result.bestGeneration(), result.absoluteError(), result.success()
            );
        }

        double best = minimize
                ? Arrays.stream(fitnessValues).min().orElseThrow()
                : Arrays.stream(fitnessValues).max().orElseThrow();

        double mean = Arrays.stream(fitnessValues).average().orElseThrow();

        String sampleSD = repetitions > 1
                ? String.format(Locale.ROOT, "%.12g",
                        sampleStandardDeviation(fitnessValues, mean))
                : "N/A";

        System.out.printf(
                Locale.ROOT,
                "SUMMARY | %s | %s | runs=%d | best=%.12g | mean=%.12g"
                + " | sample SD=%s | successes=%d/%d (%.1f%%)%n",
                problemName, results.get(0).strategy(), repetitions,
                best, mean, sampleSD, successes, repetitions,
                100.0 * successes / repetitions
        );

        return List.copyOf(results);
    }
}
