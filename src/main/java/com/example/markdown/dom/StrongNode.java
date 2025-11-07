package com.example.markdown.dom;

import java.util.Collections;
import java.util.List;

public final class StrongNode implements InlineNode {
    private final List<InlineNode> children;

    public StrongNode(List<InlineNode> children) {
        this.children = List.copyOf(children);
    }

    public List<InlineNode> children() {
        return Collections.unmodifiableList(children);
    }
}
