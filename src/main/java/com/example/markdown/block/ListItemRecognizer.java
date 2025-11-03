package com.example.markdown.block;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class ListItemRecognizer implements BlockRecognizer {
    private static final Pattern ORDERED = Pattern.compile("\\d+\\.\\s+.+");
    private static final Pattern UNORDERED = Pattern.compile("[+*-]\\s+.+");

    @Override
    public boolean canStart(BlockReaderContext context) {
        String trimmed = context.currentLine().stripLeading();
        return ORDERED.matcher(trimmed).matches() || UNORDERED.matcher(trimmed).matches();
    }

    @Override
    public Block read(BlockReaderContext context) {
        var lines = new ArrayList<String>();
        boolean ordered = ORDERED.matcher(context.currentLine().stripLeading()).matches();
        while (context.hasMoreLines()) {
            String line = context.currentLine();
            String trimmed = line.stripLeading();
            if (trimmed.isBlank()) {
                break;
            }
            if (!(ORDERED.matcher(trimmed).matches() || UNORDERED.matcher(trimmed).matches())
                    && !line.startsWith("  ") && !line.startsWith("\t")) {
                break;
            }
            lines.add(line);
            context.advance();
        }
        return new Block(BlockType.LIST_ITEM, lines, ordered ? "ordered" : "unordered");
    }

    @Override
    public BlockType blockType() {
        return BlockType.LIST_ITEM;
    }
}
