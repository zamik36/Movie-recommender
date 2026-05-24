package com.example.cinema.ml;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SequenceBuilderTest {
    private final SequenceBuilder sequenceBuilder = new SequenceBuilder();

    @Test
    void padsSequenceOnTheLeft() {
        assertThat(sequenceBuilder.buildPaddedSequence(List.of(1, 2, 3), 5))
                .containsExactly(0, 0, 1, 2, 3);
    }

    @Test
    void clipsOldestItems() {
        assertThat(sequenceBuilder.buildPaddedSequence(List.of(1, 2, 3, 4), 2))
                .containsExactly(3, 4);
    }
}
