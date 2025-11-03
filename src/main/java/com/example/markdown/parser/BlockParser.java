package com.example.markdown.parser;

import com.example.markdown.block.Block;
import com.example.markdown.dom.BlockNode;
import com.example.markdown.dom.CodeBlockNode;
import com.example.markdown.dom.HeadingNode;
import com.example.markdown.dom.HorizontalRuleNode;
import com.example.markdown.dom.ListItemNode;
import com.example.markdown.dom.ListNode;
import com.example.markdown.dom.ParagraphNode;
import com.example.markdown.dom.QuoteNode;
import com.example.markdown.inline.InlineParser;
import com.example.markdown.lexer.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BlockParser {
    private static final Pattern ORDERED_MARKER = Pattern.compile("(\\d+\\.\\s+)(.+)");
    private static final Pattern UNORDERED_MARKER = Pattern.compile("([+*-]\\s+)(.+)");

    private final InlineParser inlineParser;
    private final Function<String, List<BlockNode>> nestedBlockParser;

    public BlockParser(InlineParser inlineParser, Function<String, List<BlockNode>> nestedBlockParser) {
        this.inlineParser = inlineParser;
        this.nestedBlockParser = nestedBlockParser;
    }

    public BlockNode parse(Block block, List<Token> tokens) {
        return switch (block.type()) {
            case PARAGRAPH -> new ParagraphNode(inlineParser.parse(tokens));
            case HEADING -> new HeadingNode(Integer.parseInt(block.info()), inlineParser.parse(tokens));
            case FENCED_CODE -> new CodeBlockNode(block.info(), block.content());
            case QUOTE -> parseQuote(block);
            case LIST_ITEM -> parseList(block);
            case HORIZONTAL_RULE -> new HorizontalRuleNode();
        };
    }

    private QuoteNode parseQuote(Block block) {
        StringBuilder builder = new StringBuilder();
        for (String line : block.lines()) {
            String trimmed = line.stripLeading();
            if (trimmed.startsWith(">")) {
                trimmed = trimmed.substring(1);
                if (trimmed.startsWith(" ")) {
                    trimmed = trimmed.substring(1);
                }
            }
            builder.append(trimmed);
            builder.append('\n');
        }
        String content = builder.toString();
        var children = nestedBlockParser.apply(content);
        return new QuoteNode(children);
    }

    private ListNode parseList(Block block) {
        boolean ordered = "ordered".equals(block.info());
        var lines = block.lines();
        var items = new ArrayList<ListItemNode>();
        var current = new ArrayList<String>();
        for (String line : lines) {
            String trimmed = line.stripLeading();
            if (ordered ? ORDERED_MARKER.matcher(trimmed).matches() : UNORDERED_MARKER.matcher(trimmed).matches()) {
                if (!current.isEmpty()) {
                    items.add(buildListItem(current));
                    current = new ArrayList<>();
                }
                current.add(removeMarker(trimmed));
            } else {
                if (current.isEmpty()) {
                    current.add(trimmed);
                } else {
                    current.add(trimmed);
                }
            }
        }
        if (!current.isEmpty()) {
            items.add(buildListItem(current));
        }
        return new ListNode(ordered, items);
    }

    private ListItemNode buildListItem(List<String> lines) {
        String content = String.join("\n", lines);
        var blocks = nestedBlockParser.apply(content);
        return new ListItemNode(blocks);
    }

    private String removeMarker(String line) {
        Matcher orderedMatcher = ORDERED_MARKER.matcher(line);
        if (orderedMatcher.matches()) {
            return orderedMatcher.group(2);
        }
        Matcher unorderedMatcher = UNORDERED_MARKER.matcher(line);
        if (unorderedMatcher.matches()) {
            return unorderedMatcher.group(2);
        }
        return line.stripLeading();
    }
}
