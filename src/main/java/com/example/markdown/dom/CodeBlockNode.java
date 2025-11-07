package com.example.markdown.dom;

import java.util.List;

public final class CodeBlockNode implements BlockNode {
    private final String language;
    private final String code;

    public CodeBlockNode(String language, String code) {
        this.language = language;
        this.code = code;
    }

    public String language() {
        return language;
    }

    public String code() {
        return code;
    }

    @Override
    public List<Node> children() {
        return List.of();
    }
}
