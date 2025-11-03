package com.example.markdown.block;

import java.util.List;

public record Block(BlockType type, List<String> lines, String info) {
    public Block {
        lines = List.copyOf(lines);
        info = info == null ? "" : info;
    }

    public String content() {
        return String.join("\n", lines);
    }
}
