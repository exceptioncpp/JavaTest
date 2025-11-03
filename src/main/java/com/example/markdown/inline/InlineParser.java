package com.example.markdown.inline;

import com.example.markdown.dom.CodeNode;
import com.example.markdown.dom.EmphasisNode;
import com.example.markdown.dom.InlineNode;
import com.example.markdown.dom.StrongNode;
import com.example.markdown.dom.TextNode;
import com.example.markdown.lexer.Token;
import com.example.markdown.lexer.TokenType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class InlineParser {

    public List<InlineNode> parse(List<Token> tokens) {
        var result = new ArrayList<InlineNode>();
        var stack = new ArrayDeque<Frame>();
        boolean inCode = false;
        var codeBuffer = new StringBuilder();

        for (Token token : tokens) {
            if (token.type() == TokenType.BACKTICK) {
                if (inCode) {
                    addNode(result, stack, new CodeNode(codeBuffer.toString()));
                    codeBuffer.setLength(0);
                }
                inCode = !inCode;
                continue;
            }
            if (inCode) {
                codeBuffer.append(token.text());
                continue;
            }
            switch (token.type()) {
                case TEXT -> addText(result, stack, token.text());
                case NEWLINE -> addText(result, stack, "\n");
                case STAR -> toggleFormatting(result, stack, TokenType.STAR);
                case DOUBLE_STAR -> toggleFormatting(result, stack, TokenType.DOUBLE_STAR);
                default -> addText(result, stack, token.text());
            }
        }

        if (inCode) {
            addText(result, stack, "`" + codeBuffer);
        }

        while (!stack.isEmpty()) {
            collapseFrameAsText(result, stack.removeLast());
        }

        return result;
    }

    private void addNode(List<InlineNode> result, Deque<Frame> stack, InlineNode node) {
        if (stack.isEmpty()) {
            result.add(node);
        } else {
            stack.peek().children.add(node);
        }
    }

    private void addText(List<InlineNode> result, Deque<Frame> stack, CharSequence text) {
        if (text.isEmpty()) {
            return;
        }
        addNode(result, stack, new TextNode(text.toString()));
    }

    private void toggleFormatting(List<InlineNode> result, Deque<Frame> stack, TokenType type) {
        if (!stack.isEmpty() && stack.peek().marker == type) {
            Frame frame = stack.pop();
            InlineNode formatted = type == TokenType.DOUBLE_STAR
                    ? new StrongNode(frame.children)
                    : new EmphasisNode(frame.children);
            addNode(result, stack, formatted);
        } else {
            stack.push(new Frame(type));
        }
    }

    private void collapseFrameAsText(List<InlineNode> result, Frame frame) {
        var builder = new StringBuilder(frame.marker == TokenType.DOUBLE_STAR ? "**" : "*");
        for (InlineNode child : frame.children) {
            if (child instanceof TextNode text) {
                builder.append(text.text());
            } else if (child instanceof CodeNode code) {
                builder.append(code.code());
            } else {
                builder.append(child.toString());
            }
        }
        result.add(new TextNode(builder.toString()));
    }

    private static final class Frame {
        private final TokenType marker;
        private final List<InlineNode> children = new ArrayList<>();

        private Frame(TokenType marker) {
            this.marker = marker;
        }
    }
}
