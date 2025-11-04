package com.example.markdown.dom;

import java.util.List;

public final class StrikethroughNode implements InlineNode {
    private final List<InlineNode> children;

    public StrikethroughNode(List<InlineNode> children) {
        this.children = List.copyOf(children);
    }

    public List<InlineNode> children() {
        return children;
    }
}
