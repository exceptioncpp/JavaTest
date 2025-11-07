package com.example.markdown.block;

import java.util.ArrayList;
import java.util.List;

public final class ParagraphRecognizer implements BlockRecognizer {

    @Override
    public boolean canStart(BlockReaderContext context) {
        return true;
    }

    @Override
    public Block read(BlockReaderContext context) {
        var lines = new ArrayList<String>();
        while (context.hasMoreLines()) {
            String line = context.currentLine();
            if (line.isBlank()) {
                break;
            }
            lines.add(line);
            context.advance();
            if (!context.hasMoreLines()) {
                break;
            }
            String next = context.currentLine();
            if (next.isBlank() || isNextBlockBoundary(next)) {
                break;
            }
        }
        return new Block(BlockType.PARAGRAPH, lines, "");
    }

    private boolean isNextBlockBoundary(String line) {
        String trimmed = line.stripLeading();
        return trimmed.startsWith("#")
                || trimmed.startsWith(">")
                || trimmed.startsWith("```")
                || trimmed.matches("[-*_]{3,}")
                || trimmed.matches("[+*-]\\s+.+")
                || trimmed.matches("\\d+\\.\\s+.+");
    }

    @Override
    public BlockType blockType() {
        return BlockType.PARAGRAPH;
    }
}
