package com.example.markdown.block;

public interface BlockRecognizer {
    boolean canStart(BlockReaderContext context);

    Block read(BlockReaderContext context);

    BlockType blockType();
}
