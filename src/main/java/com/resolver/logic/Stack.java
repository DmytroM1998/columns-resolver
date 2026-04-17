package com.resolver.logic;

public class Stack {
    private final Block[] blocks;

    public Stack(Block bot, Block mid, Block top) {
        this.blocks = new Block[] { bot, mid, top };
    }

    public static Stack fromString(String s) {
        if (s.length() != 3) {
            throw new IllegalArgumentException("Stack must have 3 blocks");
        }
        return new Stack(
                Block.valueOf(String.valueOf(s.charAt(0))),
                Block.valueOf(String.valueOf(s.charAt(1))),
                Block.valueOf(String.valueOf(s.charAt(2))));
    }

    public Stack swap(int times) {
        times = times % 3;
        if (times == 0) {
            return this;
        }
        Block[] current = this.blocks;
        for (int i = 0; i < times; i++) {
            Block[] next = new Block[3];
            next[2] = current[0]; // bot goes to top
            next[1] = current[2]; // top goes to mid
            next[0] = current[1]; // mid goes to bot
            current = next;
        }
        return new Stack(current[0], current[1], current[2]);
    }

    public Block getBot() {
        return blocks[0];
    }

    public Block getMid() {
        return blocks[1];
    }

    public Block getTop() {
        return blocks[2];
    }

    public boolean isStarStack() {
        return blocks[0] == Block.X && blocks[1] == Block.X && blocks[2] == Block.X;
    }

    public Block get(int i) {
        return blocks[i];
    }

    @Override
    public String toString() {
        return blocks[0].name() + blocks[1].name() + blocks[2].name();
    }
}
