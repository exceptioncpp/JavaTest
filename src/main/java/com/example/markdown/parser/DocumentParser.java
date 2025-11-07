package com.example.markdown.parser;

import com.example.markdown.block.Block;
import com.example.markdown.block.BlockReader;
import com.example.markdown.block.BlockRecognizer;
import com.example.markdown.block.FencedCodeRecognizer;
import com.example.markdown.block.HeaderRecognizer;
import com.example.markdown.block.HorizontalRuleRecognizer;
import com.example.markdown.block.ListItemRecognizer;
import com.example.markdown.block.ParagraphRecognizer;
import com.example.markdown.block.QuoteRecognizer;
import com.example.markdown.dom.BlockNode;
import com.example.markdown.dom.DocumentNode;
import com.example.markdown.inline.InlineParser;
import com.example.markdown.lexer.Lexer;

import java.util.ArrayList;
import java.util.List;

public final class DocumentParser {
    private final BlockReader blockReader;
    private final Lexer lexer;
    private final InlineParser inlineParser;
    private final BlockParser blockParser;

    public DocumentParser() {
        this.inlineParser = new InlineParser();
        this.blockReader = new BlockReader(buildRecognizers());
        this.lexer = new Lexer();
        this.blockParser = new BlockParser(inlineParser, this::parseBlocksInternal);
    }

    public DocumentNode parse(String markdown) {
        return new DocumentNode(parseBlocksInternal(markdown));
    }

    private List<BlockNode> parseBlocksInternal(String markdown) {
        var blocks = blockReader.readBlocks(markdown == null ? "" : markdown);
        var nodes = new ArrayList<BlockNode>();
        for (Block block : blocks) {
            var tokens = lexer.tokenize(block);
            nodes.add(blockParser.parse(block, tokens));
        }
        return nodes;
    }

    private List<BlockRecognizer> buildRecognizers() {
        return List.of(
                new FencedCodeRecognizer(),
                new HorizontalRuleRecognizer(),
                new HeaderRecognizer(),
                new QuoteRecognizer(),
                new ListItemRecognizer(),
                new ParagraphRecognizer()
        );
    }
}
