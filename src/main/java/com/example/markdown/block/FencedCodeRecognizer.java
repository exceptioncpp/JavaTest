package com.example.markdown.block;

import java.util.ArrayList;
import java.util.List;

public final class FencedCodeRecognizer implements BlockRecognizer {

    @Override
    public boolean canStart(BlockReaderContext context) {
        String line = context.currentLine().stripLeading();
        return line.startsWith("```");
    }

    @Override
    public Block read(BlockReaderContext context) {
        String fenceLine = context.currentLine();
        String trimmed = fenceLine.stripLeading();
        String info = trimmed.length() > 3 ? trimmed.substring(3).trim() : "";
        context.advance();
        var lines = new ArrayList<String>();
        while (context.hasMoreLines()) {
            String line = context.currentLine();
            if (line.stripLeading().startsWith("```") ) {
                context.advance();
                break;
            }
            lines.add(line);
            context.advance();
        }
        return new Block(BlockType.FENCED_CODE, lines, info);
    }

    @Override
    public BlockType blockType() {
        return BlockType.FENCED_CODE;
    }
}
