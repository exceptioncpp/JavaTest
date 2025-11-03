package com.example.markdown.block;

import java.util.List;

public final class HorizontalRuleRecognizer implements BlockRecognizer {

    @Override
    public boolean canStart(BlockReaderContext context) {
        String trimmed = context.currentLine().strip();
        return trimmed.matches("([-*_]\\s*){3,}");
    }

    @Override
    public Block read(BlockReaderContext context) {
        String line = context.currentLine();
        context.advance();
        return new Block(BlockType.HORIZONTAL_RULE, List.of(line), "");
    }

    @Override
    public BlockType blockType() {
        return BlockType.HORIZONTAL_RULE;
    }
}
