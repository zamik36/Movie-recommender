package com.example.cinema.ml;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SequenceBuilder {
    public long[] buildPaddedSequence(List<Integer> modelIndices, int sequenceLength) {
        List<Integer> clipped = new ArrayList<>(modelIndices);
        if (clipped.size() > sequenceLength) {
            clipped = clipped.subList(clipped.size() - sequenceLength, clipped.size());
        }
        long[] result = new long[sequenceLength];
        int offset = sequenceLength - clipped.size();
        for (int i = 0; i < clipped.size(); i++) {
            result[offset + i] = clipped.get(i);
        }
        return result;
    }
}
