package com.example.markdown.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class BlockReader {
    private final List<BlockRecognizer> recognizers;

    public BlockReader(List<BlockRecognizer> recognizers) {
        this.recognizers = List.copyOf(recognizers);
    }

    public List<Block> readBlocks(String content) {
        var lines = content.replace("\r", "").split("\n", -1);
        var context = new BlockReaderContext(new ArrayList<>(Arrays.asList(lines)));
        var blocks = new ArrayList<Block>();

        while (context.hasMoreLines()) {
            if (context.currentLine().isBlank()) {
                context.advance();
                continue;
            }
            Block block = recognizeBlock(context);
            blocks.add(block);
        }
        return blocks;
    }

    private Block recognizeBlock(BlockReaderContext context) {
        for (var recognizer : recognizers) {
            if (recognizer.canStart(context)) {
                return recognizer.read(context);
            }
        }
        throw new IllegalStateException("No block recognizer found at line " + context.index());
    }
}
