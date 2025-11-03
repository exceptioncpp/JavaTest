package com.example.markdown.dom;

public sealed interface InlineNode extends Node permits TextNode, EmphasisNode, StrongNode, CodeNode {
}
