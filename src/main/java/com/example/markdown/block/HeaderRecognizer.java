package com.example.markdown.block;

import java.util.List;

public final class HeaderRecognizer implements BlockRecognizer {

    @Override
    public boolean canStart(BlockReaderContext context) {
        String line = context.currentLine();
        if (line == null) {
            return false;
        }
        int hashes = countLeading(line, '#');
        return hashes > 0 && hashes <= 6 && (line.length() == hashes || line.charAt(hashes) == ' ');
    }

    @Override
    public Block read(BlockReaderContext context) {
        String line = context.currentLine();
        int hashes = countLeading(line, '#');
        String content = line.substring(Math.min(line.length(), hashes)).stripLeading();
        context.advance();
        return new Block(BlockType.HEADING, List.of(content), Integer.toString(hashes));
    }

    @Override
    public BlockType blockType() {
        return BlockType.HEADING;
    }

    private int countLeading(String line, char target) {
        int count = 0;
        while (count < line.length() && line.charAt(count) == target) {
            count++;
        }
        return count;
    }
}
