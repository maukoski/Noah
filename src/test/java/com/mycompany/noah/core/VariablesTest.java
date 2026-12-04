package com.mycompany.noah.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class VariablesTest {

    @Test
    void shouldStoreInitialVariablesAndReplaceThemWithSetX() {
        String[] initial = {"101", "011"};
        Variables variables = new Variables(initial);
        assertArrayEquals(initial, variables.getX());

        String[] replacement = {"000", "111", "010"};
        variables.setX(replacement);
        assertArrayEquals(replacement, variables.getX());
    }
}