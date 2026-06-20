# Columns Resolver

## Overview

This project processes Columns stack sequences and generates optimized solutions. Each solution describes the steps needed to place stacks in columns and determine the number of required swaps.

## Core Component: Resolver

The **Resolver** tool uses the **Beam search algorithm** with heuristic criteria to find solutions efficiently. Heuristic parameters are configured in:
```
src/main/resources/columns*_config.properties
```

Output is generated as HTML reports containing solutions based on the configured criteria.

### Why Beam Search?

The Beam search algorithm was chosen because it follows the **Pareto principle**. While other algorithms may produce better results, Beam search offers the best balance between solution quality and computation time.

## Additional Tools

For detailed documentation on each tool, read the comments inside the corresponding Java classes.

### SolutionDescriber

Generates HTML solution reports from a provided solution plan. Originally designed to document the [Super Columns playaround TAS](https://www.youtube.com/watch?v=zKjwc6remhI) based on my manual notes.

### SequenceEvaluator

Sorts stack sequence text files by the number of stacks containing 3 identical blocks.

### SolutionReverser

Intended to generate solutions optimized for maximum combo chains. **Currently non-functional.**

After sharing the Super Columns TAS in the TASVideos community, a CS engineer suggested that maximum combo chains require manual construction rather than programmatic generation. Even Claude Code Opus 4.7 (at xhigh effort) could not provide useful suggestions, even after I digitized that TAS and shared with it.

**Contributions welcome!** If you have ideas for programmatically generating proper maximum combo chains, please open an issue or submit a pull request.

## Lua scripts

"bizhawk-lua" folder contains helpful Lua scripts used to export stack sequences from actual Sega Genesis games, put a solution in through gamepad inputs and manipulate opponent actions to win battles quicker.

## Requirements

- **Java Runtime Environment (JRE):** Version 25 (may work with JRE 17+)
  - Java 25 was chosen to leverage the latest JVM optimizations
- **IDE:** Required to build and run tools
  - Tested on: IntelliJ IDEA, Visual Studio Code

## Notes

- The project contains hardcoded values that require recompilation to apply heuristic changes
- Originally developed for personal use
