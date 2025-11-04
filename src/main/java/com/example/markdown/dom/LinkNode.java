package com.example.markdown.dom;

import java.util.List;

public final class LinkNode implements InlineNode {
    private final String destination;
    private final String title;
    private final List<InlineNode> children;

    public LinkNode(String destination, String title, List<InlineNode> children) {
        this.destination = destination;
        this.title = title;
        this.children = List.copyOf(children);
    }

    public String destination() {
        return destination;
    }

    public String title() {
        return title;
    }

    public List<InlineNode> children() {
        return children;
    }
}
