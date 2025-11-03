package com.example.markdown.block;

import java.util.ArrayList;
import java.util.List;

public final class QuoteRecognizer implements BlockRecognizer {

    @Override
    public boolean canStart(BlockReaderContext context) {
        return context.currentLine().stripLeading().startsWith("> ")
                || context.currentLine().stripLeading().equals(">")
                || context.currentLine().stripLeading().startsWith(">");
    }

    @Override
    public Block read(BlockReaderContext context) {
        var lines = new ArrayList<String>();
        while (context.hasMoreLines()) {
            String line = context.currentLine();
            if (!line.stripLeading().startsWith(">")) {
                break;
            }
            lines.add(line);
            context.advance();
        }
        return new Block(BlockType.QUOTE, lines, "");
    }

    @Override
    public BlockType blockType() {
        return BlockType.QUOTE;
    }
}
