package com.columns3.output;

import com.columns3.logic.Point;
import com.columns3.logic.Block;

import java.util.List;
import java.util.Set;

public interface CascadeRecorder {
    void record(Block[][] gridBeforeGravity, List<Set<Point>> matchedLines, int stepScore, int comboDepth);
}
