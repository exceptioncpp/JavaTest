package com.example.markdown.dom;

import java.util.Collections;
import java.util.List;

public final class ListItemNode implements BlockNode {
    private final List<BlockNode> children;

    public ListItemNode(List<BlockNode> children) {
        this.children = List.copyOf(children);
    }

    @Override
    public List<Node> children() {
        return Collections.unmodifiableList(children);
    }

    public List<BlockNode> blocks() {
        return Collections.unmodifiableList(children);
    }
}
