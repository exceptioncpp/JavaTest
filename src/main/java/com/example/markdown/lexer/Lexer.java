package com.example.markdown.lexer;

import com.example.markdown.block.Block;
import com.example.markdown.block.BlockType;

import java.util.ArrayList;
import java.util.List;

public final class Lexer {

    public List<Token> tokenize(Block block) {
        if (block.type() == BlockType.FENCED_CODE) {
            return List.of(new Token(TokenType.TEXT, block.content()));
        }
        var tokens = new ArrayList<Token>();
        var content = block.content();
        int index = 0;
        while (index < content.length()) {
            char current = content.charAt(index);
            if (current == '\n') {
                tokens.add(new Token(TokenType.NEWLINE, "\n"));
                index++;
                continue;
            }
            if (current == '`') {
                tokens.add(new Token(TokenType.BACKTICK, "`"));
                index++;
                continue;
            }
            if (current == '*') {
                if (index + 1 < content.length() && content.charAt(index + 1) == '*') {
                    tokens.add(new Token(TokenType.DOUBLE_STAR, "**"));
                    index += 2;
                } else {
                    tokens.add(new Token(TokenType.STAR, "*"));
                    index++;
                }
                continue;
            }
            int start = index;
            while (index < content.length()) {
                char ch = content.charAt(index);
                if (ch == '*' || ch == '`' || ch == '\n') {
                    break;
                }
                index++;
            }
            tokens.add(new Token(TokenType.TEXT, content.substring(start, index)));
        }
        return tokens;
    }
}
