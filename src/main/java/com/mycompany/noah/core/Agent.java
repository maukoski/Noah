package com.mycompany.noah.core;

import com.mycompany.noah.core.selection.SelectionStrategy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import java.util.function.Supplier;
import javax.swing.JFrame;
import org.knowm.xchart.XChartPanel;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;

/**
 * The Agent class implements a genetic algorithm framework for evolving a
 * population of individuals. It supports selection, crossover, mutation, and
 * optimization processes (minimization or maximization) for a specified number
 * of generations (epochs).
 *
 * @param <T> the type of Individual used in the genetic algorithm
 * @author MAUKOSKI, W. X.
 */
public class Agent<T extends Individual<?>> {

    /**
     * Array of individuals that make up the current population.
     */
    private Individual[] population;

    /**
     * The fixed size of the population.
     */
    private final int populationSize;

    /**
     * The best individual found so far during the evolutionary process.
     */
    private Best best;

    /**
     * Number of generations (epochs) to be executed.
     */
    private final int epoch;

    /**
     * Number of individuals selected for reproduction.
     */
    private final int sizeSelection;

    /**
     * Constant representing the minimization optimization mode.
     */
    public final static String MINIMIZATION = "MINIMIZATION";

    /**
     * Constant representing the maximization optimization mode.
     */
    public final static String MAXIMIZATION = "MAXIMIZATION";

    /**
     * Constant representing the tournament selection strategy.
     */
    public final static String TOURNAMENT = "TOURNAMENT";

    /**
     * Constant representing the roulette wheel selection strategy.
     */
    public final static String ROULETTE = "ROULETTE";

    /**
     * Constant representing the ranking selection strategy.
     */
    public final static String RANKING = "RANKING";

    /**
     * The optimization mode used by the algorithm (minimization or maximization).
     */
    private String optimazionalMode;

    /**
     * The selection strategy employed to choose individuals for reproduction.
     */
    private SelectionStrategy selection;

    /**
     * History of the best fitness value at each generation.
     */
    private final ArrayList<Double> fitnessHistory;

    /**
     * Supplier used to create new individuals.
     */
    private Supplier<Individual> individualSupplier;

    /**
     * Constructs an Agent and initializes a population using the supplied
     * individual constructor.
     *
     * @param individualConstructor a Supplier that provides instances of the
     * concrete Individual class
     * @param populationSize the size of the population of individuals
     * @param epoch the number of generations (epochs) to run the algorithm
     * @param sizeSelection the number of individuals selected for reproduction
     */
    public Agent(Supplier<Individual> individualConstructor, int populationSize, int epoch, int sizeSelection) {
        this.individualSupplier = individualConstructor;  // guarda referência
        this.populationSize = populationSize;
        this.epoch = epoch;
        this.sizeSelection = sizeSelection;
        this.fitnessHistory = new ArrayList<>();
        this.poplationInitialization(individualConstructor);

    }

    /**
     * Constructs an Agent using an existing population of individuals.
     *
     * @param populationSize the size of the population of individuals
     * @param epoch the number of generations (epochs) to run the algorithm
     * @param sizeSelection the number of individuals selected for reproduction
     * @param population the initial population of individuals
     */
    public Agent(int populationSize, int epoch, int sizeSelection, Individual[] population) {
        this.populationSize = populationSize;
        this.epoch = epoch;
        this.sizeSelection = sizeSelection;
        this.fitnessHistory = new ArrayList<>();
        this.population = population;
    }

    /**
     * Constructs an Agent using an existing population and a selection
     * strategy.
     *
     * @param populationSize the size of the population of individuals
     * @param epoch the number of generations (epochs) to run the algorithm
     * @param sizeSelection the number of individuals selected for reproduction
     * @param selection the selection strategy used to generate new individuals
     * @param population the initial population of individuals
     */
    public Agent(int populationSize, int epoch, int sizeSelection,
            SelectionStrategy selection, Individual[] population) {
        this.populationSize = populationSize;
        this.epoch = epoch;
        this.sizeSelection = sizeSelection;
        this.selection = selection;               // ←  store de strategy
        this.fitnessHistory = new ArrayList<>();
        this.population = population;
    }

    /**
     * Initializes the population by creating individuals using the provided
     * constructor.
     *
     * @param individualConstructor a Supplier that provides instances of the
     * concrete Individual class
     */
    private void poplationInitialization(Supplier<Individual> individualConstructor) {
        this.population = new Individual[populationSize];
        for (int i = 0; i < this.populationSize; i++) {
            this.population[i] = individualConstructor.get();
        }
    }

    /**
     * Executes the genetic algorithm for a specified number of epochs,
     * optimizing either for minimization or maximization of fitness. In each
     * epoch, the population is evaluated, and new individuals are generated
     * based on the selected optimization method and selection mode.
     *
     * @param optimization either {@code MINIMIZATION} or {@code MAXIMIZATION}
     * to define the fitness optimization goal.
     * @param selection the selection strategy to use for generating the next
     * generation, such as {@code TOURNAMENT} or {@code ROULETTE}.
     */
    public void run(String optimization, SelectionStrategy selection) {
        this.best = new Best();
        this.best.setGeneration(0);
        this.best.setIndividual(this.population[0]);
        this.optimazionalMode = optimization;
        int newIndividuasl = this.sizeSelection;

        for (int i = 0; i < epoch; i++) {
            switch (optimization) {
                case MINIMIZATION -> {
                    Arrays.sort(this.population);
                    if (this.best.getIndividual().getFitness() > this.population[0].getFitness()) {
                        this.best.setIndividual(this.population[0]);
                        this.best.setGeneration(i);
                    }
                }

                case MAXIMIZATION -> {
                    Arrays.sort(this.population, Comparator.reverseOrder());
                    if (this.best.getIndividual().getFitness() < this.population[0].getFitness()) {
                        this.best.setIndividual(this.population[0]);
                        this.best.setGeneration(i);
                    }
                }

                default -> {
                    System.out.println("Please, select a valid optimization method (MINIMIZATION or MAXIMIZATION).");
                    System.exit(0);
                }
            }

            // Add the best individual's fitness to the history list
            fitnessHistory.add(this.best.getIndividual().getFitness());

            // Generate the new generation with the chosen selection mode
            this.newGeneration(newIndividuasl, selection);
        }

        // Plot the fitness evolution over generations
        //this.plotFitnessHistory();
    }

    /**
     * Creates a new generation of individuals based on the specified selection
     * mode.
     *
     * @param newIndividuasl the number of new individuals to generate
     */
    private void newGeneration(int newIndividuasl, SelectionStrategy selection) {
        this.population = selection.evolvePopulation(population, newIndividuasl, optimazionalMode);
    }

    /**
     * Performs linear ranking selection to generate a new generation.
     * <p>
     * The population must be sorted beforehand (best individual at index 0).
     * Each individual receives a weight proportional to its rank position: the
     * best receives the highest weight, the worst the lowest, following a
     * decreasing linear distribution. Then, {@code newIndividuasl / 2} parent
     * pairs are drawn with probability proportional to these weights and
     * replaced by the children generated via crossover.
     * </p>
     *
     * @param newIndividuasl total number of individuals to be replaced (must be
     * even). Corresponds to the number of selected parents (each pair produces
     * two children that replace the parents).
     */
    public void ranking(int newIndividuasl) {
        double[] ranking = new double[this.population.length];

        int n = (((1 + this.population.length) * this.population.length) / 2);

        for (int i = 0; i < ranking.length; i++) {
            ranking[i] = (this.populationSize - i);
        }

        Random r = new Random();

        for (int j = 0; j < newIndividuasl / 2; j++) {

            double fatherSelectedIndex = r.nextInt(n);
            double motherSelectedIndex = r.nextInt(n);

            Individual father;

            int fatherIndex = 0;
            while (fatherSelectedIndex > 0) {
                fatherSelectedIndex -= ranking[fatherIndex];
                fatherIndex++;
            }

            father = population[fatherIndex];

            int MotherIndex = 0;
            while (motherSelectedIndex > 0) {
                motherSelectedIndex -= ranking[MotherIndex];
                MotherIndex++;
            }

            Individual[] children = father.crossover(this.population[MotherIndex]);

            population[fatherIndex] = children[0];
            population[MotherIndex] = children[1];
        }
    }

    /**
     * Resets the agent to its initial state by creating a new population,
     * clearing the fitness history, and removing the previously stored best
     * individual.
     */
    public void reset() {
        this.poplationInitialization(this.individualSupplier);
        this.fitnessHistory.clear();
        this.best = null; // será recriado no próximo run()
    }

    /**
     * Plots the fitness history over the generations using XChart.
     */
    public void plotFitnessHistory() {
        XYChart chart = new XYChartBuilder().width(800).height(600).title("Fitness Over Generations")
                .xAxisTitle("Generation").yAxisTitle("Fitness").build();

        // Converting the fitnessHistory list to an array
        double[] fitnessArray = fitnessHistory.stream().mapToDouble(Double::doubleValue).toArray();
        double[] generations = new double[fitnessArray.length];
        for (int i = 0; i < generations.length; i++) {
            generations[i] = i;
        }

        // Adding data to the chart
        chart.addSeries("Best Fitness", generations, fitnessArray);

        // Displaying the chart in a window
        JFrame frame = new JFrame("Fitness Plot");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        XChartPanel<XYChart> panel = new XChartPanel<>(chart);
        frame.add(panel);
        frame.pack();
        frame.setVisible(true);
    }

    /**
     * Returns the Supplier used to create new individuals, including during
     * benchmark executions.
     *
     * @return the Supplier used to create new individuals
     */
    public Supplier<Individual> getIndividualSupplier() {
        return this.individualSupplier;
    }

    /**
     * Returns the current population of individuals managed by the agent.
     *
     * @return the current population
     */
    public Individual[] getPopulation() {
        return population;
    }

    /**
     * Returns the best individual found throughout all executed epochs.
     *
     * @return the best individual found during the evolutionary process
     */
    public Best getBest() {
        return best;
    }

    /**
     * Returns the configured size of the population.
     *
     * @return the population size
     */
    public int getPopulationSize() {
        return populationSize;
    }

    /**
     * Returns the current number of epochs configured for the algorithm.
     *
     * @return the number of epochs
     */
    public int getEpoch() {
        return epoch;
    }

    /**
     * Returns the number of individuals selected to create a new population.
     *
     * @return the number of selected individuals
     */
    public int getSizeSelection() {
        return sizeSelection;
    }

}