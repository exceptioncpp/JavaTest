package com.example.markdown.dom;

import java.util.List;

public sealed interface BlockNode extends Node permits DocumentNode, ParagraphNode, HeadingNode,
        CodeBlockNode, QuoteNode, ListNode, ListItemNode, HorizontalRuleNode {
    List<? extends Node> children();
}
