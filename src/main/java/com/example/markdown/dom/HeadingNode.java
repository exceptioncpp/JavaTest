package com.example.markdown.dom;

import java.util.Collections;
import java.util.List;

public final class HeadingNode implements BlockNode {
    private final int level;
    private final List<InlineNode> children;

    public HeadingNode(int level, List<InlineNode> children) {
        this.level = level;
        this.children = List.copyOf(children);
    }

    public int level() {
        return level;
    }

    @Override
    public List<Node> children() {
        return Collections.unmodifiableList(children);
    }

    public List<InlineNode> inlines() {
        return Collections.unmodifiableList(children);
    }
}
