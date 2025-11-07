package com.example.markdown.dom;

import java.util.Collections;
import java.util.List;

public final class ParagraphNode implements BlockNode {
    private final List<InlineNode> children;

    public ParagraphNode(List<InlineNode> children) {
        this.children = List.copyOf(children);
    }

    @Override
    public List<Node> children() {
        return Collections.unmodifiableList(children);
    }

    public List<InlineNode> inlines() {
        return Collections.unmodifiableList(children);
    }
}
