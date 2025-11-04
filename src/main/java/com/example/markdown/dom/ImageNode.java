package com.example.markdown.dom;

public final class ImageNode implements InlineNode {
    private final String destination;
    private final String title;
    private final String altText;

    public ImageNode(String destination, String title, String altText) {
        this.destination = destination;
        this.title = title;
        this.altText = altText;
    }

    public String destination() {
        return destination;
    }

    public String title() {
        return title;
    }

    public String altText() {
        return altText;
    }
}
