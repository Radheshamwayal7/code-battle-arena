package com.example.backend;

import java.util.List;
import java.util.Map;

public class TestCases {

    public static final Map<Long, List<TestCase>> ALL = Map.of(
            1L, List.of(
                    new TestCase("5 7", "12"),
                    new TestCase("-3 3", "0"),
                    new TestCase("100 250", "350")
            ),
            2L, List.of(
                    new TestCase("hello", "olleh"),
                    new TestCase("Java", "avaJ"),
                    new TestCase("a", "a")
            )
    );
}