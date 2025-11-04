package com.example.markdown;

import com.example.markdown.dom.CodeBlockNode;
import com.example.markdown.dom.DocumentNode;
import com.example.markdown.dom.HeadingNode;
import com.example.markdown.dom.HardBreakNode;
import com.example.markdown.dom.HorizontalRuleNode;
import com.example.markdown.dom.ImageNode;
import com.example.markdown.dom.ListNode;
import com.example.markdown.dom.ParagraphNode;
import com.example.markdown.dom.QuoteNode;
import com.example.markdown.dom.StrongNode;
import com.example.markdown.dom.TextNode;
import com.example.markdown.dom.LinkNode;
import com.example.markdown.dom.StrikethroughNode;
import com.example.markdown.parser.DocumentParser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class DocumentParserTest {

    @Test
    void parsesBasicDocument() {
        var parser = new DocumentParser();
        String markdown = "# Title\n\nHello *world* and **friends**.\n\n---\n\n> Quote line";

        DocumentNode document = parser.parse(markdown);

        assertThat(document.blocks()).hasSize(4);
        assertThat(document.blocks().get(0)).isInstanceOf(HeadingNode.class);
        var paragraph = (ParagraphNode) document.blocks().get(1);
        assertThat(paragraph.inlines())
                .anyMatch(node -> node instanceof TextNode text && text.text().contains("Hello"))
                .anyMatch(node -> node instanceof StrongNode)
                .anyMatch(node -> node instanceof com.example.markdown.dom.EmphasisNode);
        assertThat(document.blocks().get(2)).isInstanceOf(HorizontalRuleNode.class);
        assertThat(document.blocks().get(3)).isInstanceOf(QuoteNode.class);
    }

    @Test
    void parsesCodeBlockAndList() {
        var parser = new DocumentParser();
        String markdown = "```java\nSystem.out.println(\"Hello\");\n```\n\n- First\n- Second";

        DocumentNode document = parser.parse(markdown);

        assertThat(document.blocks()).hasSize(2);
        assertThat(document.blocks().get(0)).isInstanceOf(CodeBlockNode.class);
        assertThat(((CodeBlockNode) document.blocks().get(0)).language()).isEqualTo("java");
        var list = (ListNode) document.blocks().get(1);
        assertThat(list.items()).hasSize(2);
        assertThat(list.items().get(0).blocks()).hasSize(1);
        assertThat(list.items().get(0).blocks().get(0)).isInstanceOf(ParagraphNode.class);
    }

    @Test
    void parsesExtendedInlineFormatting() {
        var parser = new DocumentParser();
        String markdown = "Paragraph with ***bold italic***, ~~strike~~, [link](https://example.com), ![alt text](image.png), and `code`.\n"
                + "Line two  \nNext line.";

        DocumentNode document = parser.parse(markdown);

        assertThat(document.blocks()).hasSize(1);
        var paragraph = (ParagraphNode) document.blocks().get(0);
        assertThat(paragraph.inlines())
                .anyMatch(node -> node instanceof com.example.markdown.dom.EmphasisNode emphasis &&
                        emphasis.children().stream().anyMatch(child -> child instanceof StrongNode strong &&
                                strong.children().stream().anyMatch(grand -> grand instanceof TextNode text && text.text().equals("bold italic"))))
                .anyMatch(node -> node instanceof StrikethroughNode strike &&
                        strike.children().stream().anyMatch(child -> child instanceof TextNode text && text.text().equals("strike")))
                .anyMatch(node -> node instanceof LinkNode link && link.destination().equals("https://example.com")
                        && link.children().stream().anyMatch(child -> child instanceof TextNode text && text.text().equals("link")))
                .anyMatch(node -> node instanceof ImageNode image && image.destination().equals("image.png") && image.altText().equals("alt text"))
                .anyMatch(node -> node instanceof com.example.markdown.dom.CodeNode code && code.code().equals("code"))
                .anyMatch(node -> node instanceof HardBreakNode);
    }
}
