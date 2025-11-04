package com.example.markdown.dom;

public final class HtmlNode implements InlineNode {
    private final String html;

    public HtmlNode(String html) {
        this.html = html;
    }

    public String html() {
        return html;
    }
}
