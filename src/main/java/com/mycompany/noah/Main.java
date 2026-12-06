/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package com.mycompany.noah;

import com.mycompany.noah.core.Agent;
import com.mycompany.noah.core.Variables;
import com.mycompany.noah.examples.unimodality.rosenbrock.IndividualRosenbrock;
import com.mycompany.noah.tools.BenchmarkRunner;
import java.util.List;

import com.mycompany.noah.core.Agent;
import com.mycompany.noah.core.selection.RankingSelection;
import com.mycompany.noah.examples.unimodality.Sphere.IndividualSphere;
import com.mycompany.noah.examples.unimodality.rosenbrock.IndividualShiftedRosenbrock;
import com.mycompany.noah.examples.multimodality.IndividualRastrigin;
import com.mycompany.noah.tools.BenchmarkRunner;
import com.mycompany.noah.core.selection.TournamentSelection;

/**
 * The main class
 *
 * @author MAUKOSKI, W. X.
 */
public class Main {

    /**
     * *
     * The main constructor
     */
    public Main() {
    }

    /**
     * The main method
     *
     * @param args main argument
     */
    public static void main(String[] args) {
        int populationSize = 1000;
        int generations = 10000;
        int selectionSize = 200;
        int repetitions = 10;
        int bits = 12;

        double mutationRate = 0.02;
        double tolerance = 1e-3;

        // Sphere: one binary string represents an unsigned integer.
        // The minimum is zero at x = 0.
        BenchmarkRunner.evaluateProblem(
                "Sphere",
                () -> new IndividualSphere(mutationRate, bits),
                RankingSelection::new,
                populationSize, generations, selectionSize, repetitions,
                Agent.MINIMIZATION, 0.0, tolerance
        );

        // Shifted Rosenbrock: the objective is Rosenbrock(x, y) - 10.
        // The point (1, 1) is representable with 12 bits per coordinate.
        BenchmarkRunner.evaluateProblem(
                "Shifted Rosenbrock",
                () -> new IndividualShiftedRosenbrock(mutationRate, bits, 2),
                RankingSelection::new,
                populationSize, generations, selectionSize, repetitions,
                Agent.MINIMIZATION, -10.0, tolerance
        );

        // Rastrigin: the 12-bit grid excludes zero. The two grid coordinates
        // closest to zero minimize the contribution of each dimension.
        int dimensions = 4;
        int maxCode = (1 << bits) - 1;
        double nearestToZero = 5.12 / maxCode;

        // x² + 10(1 - cos(2πx)) = x² + 20 sin²(πx)
        double sine = Math.sin(Math.PI * nearestToZero);
        double gridMinimum = dimensions
                * (nearestToZero * nearestToZero + 20.0 * sine * sine);

        BenchmarkRunner.evaluateProblem(
                "Rastrigin",
                () -> new IndividualRastrigin(mutationRate, bits, dimensions),
                RankingSelection::new,
                populationSize, generations, selectionSize, repetitions,
                Agent.MINIMIZATION, gridMinimum, tolerance
        );
        BenchmarkRunner.evaluateProblem(
                "Rastrigin",
                () -> new IndividualRastrigin(mutationRate, bits, dimensions),
                () -> new TournamentSelection(3),
                populationSize, generations, selectionSize, repetitions,
                Agent.MINIMIZATION, gridMinimum, tolerance
        );
    }

}
