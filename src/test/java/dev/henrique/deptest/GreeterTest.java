package dev.henrique.deptest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GreeterTest {
    @Test
    void greetsName() {
        assertEquals("Olá, Ana!", Greeter.greet("ana"));
    }

    @Test
    void usesDefaultWhenNull() {
        assertEquals("Olá, Mundo!", Greeter.greet(null));
    }

    @Test
    void usesDefaultWhenBlank() {
        assertEquals("Olá, Mundo!", Greeter.greet("  "));
    }
}
