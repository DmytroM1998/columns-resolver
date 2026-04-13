package com.resolver.output;

import com.resolver.logic.Point;
import com.resolver.logic.Block;

import java.util.List;
import java.util.Set;

public interface CascadeRecorder {
    void record(Block[][] gridBeforeGravity, List<Set<Point>> matchedLines, int stepScore, int comboDepth);
}
