package com.example.markdown.dom;

import java.util.Collections;
import java.util.List;

public final class EmphasisNode implements InlineNode {
    private final List<InlineNode> children;

    public EmphasisNode(List<InlineNode> children) {
        this.children = List.copyOf(children);
    }

    public List<InlineNode> children() {
        return Collections.unmodifiableList(children);
    }
}
