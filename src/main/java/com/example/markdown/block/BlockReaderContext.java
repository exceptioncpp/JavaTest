package com.example.markdown.block;

import java.util.List;

public final class BlockReaderContext {
    private final List<String> lines;
    private int index;

    public BlockReaderContext(List<String> lines) {
        this.lines = lines;
        this.index = 0;
    }

    public boolean hasMoreLines() {
        return index < lines.size();
    }

    public String currentLine() {
        return lines.get(index);
    }

    public String lineAt(int offset) {
        int position = index + offset;
        if (position < 0 || position >= lines.size()) {
            return null;
        }
        return lines.get(position);
    }

    public void advance() {
        advanceBy(1);
    }

    public void advanceBy(int count) {
        index = Math.min(lines.size(), index + count);
    }

    public int index() {
        return index;
    }

    public List<String> slice(int startInclusive, int endExclusive) {
        return lines.subList(Math.max(0, startInclusive), Math.min(endExclusive, lines.size()));
    }
}
