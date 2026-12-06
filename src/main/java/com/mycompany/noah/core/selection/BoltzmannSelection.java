package com.mycompany.noah.core.selection;

import com.mycompany.noah.core.Agent;
import com.mycompany.noah.core.Individual;
import java.util.Random;

/**
 * Selects parents with replacement using Boltzmann weights.
 *
 * <p>Lower fitness values are favored in minimization, and higher fitness
 * values are favored in maximization. The first selection call uses the
 * initial temperature. Each subsequent call increases the selection pressure
 * according to the cooling schedule T = T0 / (1 + generation).</p>
 *
 * <p>Create a new strategy instance for each independent run so that the
 * cooling schedule starts at the initial temperature.</p>
 *
 * @author MAUKOSKI, W. X.
 */
public class BoltzmannSelection implements SelectionStrategy {

    private final double initialTemperature;
    private final Random random = new Random();
    private long generation;

    /**
     * Creates a Boltzmann selection strategy.
     *
     * @param initialTemperature finite, strictly positive starting temperature
     * @throws IllegalArgumentException if the temperature is invalid
     */
    public BoltzmannSelection(double initialTemperature) {
        if (!Double.isFinite(initialTemperature) || initialTemperature <= 0.0) {
            throw new IllegalArgumentException(
                    "Initial temperature must be finite and greater than zero.");
        }

        this.initialTemperature = initialTemperature;
    }

    /**
     * Samples parent indices according to their Boltzmann weights.
     * Individuals with equal fitness receive equal weights. The population
     * and its ordering are preserved.
     *
     * @param population population from which parents are selected
     * @param populationSize number of individuals considered
     * @param numParents number of parent indices to return
     * @param optimizationMode {@link Agent#MINIMIZATION} or
     *                         {@link Agent#MAXIMIZATION}
     * @return selected indices, in sampling order
     * @throws IllegalArgumentException if the mode, sizes or fitness values
     *                                  are invalid
     */
    @Override
    public int[] selectParents(Individual<?>[] population, int populationSize,
            int numParents, String optimizationMode) {

        boolean maximize = Agent.MAXIMIZATION.equals(optimizationMode);
        if (!maximize && !Agent.MINIMIZATION.equals(optimizationMode)) {
            throw new IllegalArgumentException(
                    "Unknown optimization mode: " + optimizationMode);
        }

        if (populationSize < 1 || populationSize > population.length) {
            throw new IllegalArgumentException(
                    "Population size must be between 1 and the array length.");
        }

        if (numParents < 0) {
            throw new IllegalArgumentException(
                    "Number of parents must be nonnegative.");
        }

        double bestFitness = population[0].getFitness();
        for (int i = 0; i < populationSize; i++) {
            double fitness = population[i].getFitness();

            if (!Double.isFinite(fitness)) {
                throw new IllegalArgumentException(
                        "Fitness must be finite at population index " + i);
            }

            if (maximize ? fitness > bestFitness : fitness < bestFitness) {
                bestFitness = fitness;
            }
        }

        double[] cumulativeWeights = new double[populationSize];
        double totalWeight = 0.0;
        double coolingFactor = 1.0 + generation;

        for (int i = 0; i < populationSize; i++) {
            double fitness = population[i].getFitness();
            double gap = maximize
                    ? bestFitness - fitness
                    : fitness - bestFitness;

            double scaledGap = gap / initialTemperature;

            // Two finite fitness values can have a difference larger than
            // Double.MAX_VALUE. Scale first if their subtraction overflows.
            if (Double.isInfinite(gap)) {
                scaledGap = maximize
                        ? bestFitness / initialTemperature - fitness / initialTemperature
                        : fitness / initialTemperature - bestFitness / initialTemperature;
            }

            // Equivalent to exp(-gap / T), with T = T0 / (1 + generation).
            double weight = Math.exp(-scaledGap * coolingFactor);
            totalWeight += weight;
            cumulativeWeights[i] = totalWeight;
        }

        int[] parents = new int[numParents];

        for (int p = 0; p < numParents; p++) {
            double point = random.nextDouble(totalWeight);
            int index = 0;

            while (index < populationSize - 1
                    && cumulativeWeights[index] <= point) {
                index++;
            }

            parents[p] = index;
        }

        generation++;
        return parents;
    }
}