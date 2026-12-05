package com.mycompany.noah.core.selection;

import com.mycompany.noah.core.Individual;

import java.util.Random;

/**
 * Selects parents using linear rank-based weights.
 * <p>
 * The population must be ordered from best to worst according to the
 * optimization objective, with the best individual at index zero. For a
 * population of size {@code N}, the individual at index {@code i} receives
 * weight {@code N - i}. Each parent is sampled independently with probability
 * proportional to its weight.
 * </p>
 * <p>
 * The default {@code evolvePopulation} method defined by
 * {@link SelectionStrategy} performs one crossover per selected pair and writes
 * the offspring back to the selected population positions.
 * </p>
 *
 * @author MAUKOSKI, W. X.
 */
public class RankingSelection implements SelectionStrategy {

    /**
     * Random number generator.
     */
    private final Random r = new Random();

    /**
     * Creates a linear rank-based parent selection strategy.
     */
    public RankingSelection() {
    }

    /**
     * Samples parent indices with replacement from the ranked population. The
     * same index may appear more than once, including within a pair. This
     * method preserves the population and its ordering.
     *
     * @param population the population ordered from best to worst
     * @param popSize the number of individuals in the population
     * @param numParents the number of parent indices to return; must be even
     * when the indices are used for pairwise crossover
     * @param optimizationMode the optimization mode defined by the caller; the
     * supplied ordering determines the rank weights
     * @return the selected indices, with each consecutive pair identifying the
     * parents for one crossover
     */
    @Override
    public int[] selectParents(Individual[] population, int popSize, int numParents,
            String optimizationMode) {
        double[] weights = new double[popSize];
        double total = 0;

        for (int i = 0; i < popSize; i++) {
            weights[i] = popSize - i;  // best (index 0) gets higher weight
            total += weights[i];
        }

        int[] parents = new int[numParents];
        for (int i = 0; i < numParents; i++) {
            double point = r.nextDouble() * total;
            double sum = 0;
            int idx = 0;

            while (idx < popSize - 1 && sum + weights[idx] < point) {
                sum += weights[idx];
                idx++;
            }
            parents[i] = idx;
        }

        return parents;
    }
}
