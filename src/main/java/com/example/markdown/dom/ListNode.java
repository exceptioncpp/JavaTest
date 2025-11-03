package com.example.markdown.dom;

import java.util.Collections;
import java.util.List;

public final class ListNode implements BlockNode {
    private final boolean ordered;
    private final List<ListItemNode> items;

    public ListNode(boolean ordered, List<ListItemNode> items) {
        this.ordered = ordered;
        this.items = List.copyOf(items);
    }

    public boolean ordered() {
        return ordered;
    }

    public List<ListItemNode> items() {
        return Collections.unmodifiableList(items);
    }

    @Override
    public List<Node> children() {
        return Collections.unmodifiableList(items);
    }
}
