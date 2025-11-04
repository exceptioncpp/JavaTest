package com.example.markdown.inline;

import com.example.markdown.dom.CodeNode;
import com.example.markdown.dom.EmphasisNode;
import com.example.markdown.dom.HardBreakNode;
import com.example.markdown.dom.HtmlNode;
import com.example.markdown.dom.ImageNode;
import com.example.markdown.dom.InlineNode;
import com.example.markdown.dom.LinkNode;
import com.example.markdown.dom.SoftBreakNode;
import com.example.markdown.dom.StrikethroughNode;
import com.example.markdown.dom.StrongNode;
import com.example.markdown.dom.TextNode;
import com.example.markdown.lexer.Token;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class InlineParser {

    public List<InlineNode> parse(List<Token> tokens) {
        StringBuilder sourceBuilder = new StringBuilder();
        for (Token token : tokens) {
            sourceBuilder.append(token.text());
        }
        ParserState state = new ParserState(sourceBuilder.toString());
        parseInlines(state);
        processDelimiters(state, null);
        return state.toList();
    }

    private void parseInlines(ParserState state) {
        while (!state.isEnd()) {
            char ch = state.peek();
            switch (ch) {
                case '\n' -> handleLineBreak(state);
                case '`' -> handleBacktick(state);
                case '\\' -> handleEscape(state);
                case '*' -> handleDelimiterRun(state, '*');
                case '_' -> handleDelimiterRun(state, '_');
                case '~' -> handleDelimiterRun(state, '~');
                case '[' -> handleOpenBracket(state, false);
                case '!' -> handleBang(state);
                case ']' -> handleCloseBracket(state);
                case '<' -> handleAngleBracket(state);
                case '&' -> handleEntity(state);
                default -> handleText(state);
            }
        }
    }

    private void handleText(ParserState state) {
        int start = state.position;
        while (!state.isEnd()) {
            char ch = state.peek();
            if (isSpecialChar(ch)) {
                break;
            }
            state.advance();
        }
        if (state.position > start) {
            state.appendText(state.slice(start, state.position));
        }
    }

    private void handleLineBreak(ParserState state) {
        int newlinePos = state.position;
        int spaces = 0;
        int backslashPos = -1;
        for (int i = newlinePos - 1; i >= 0 && state.input.charAt(i) == ' '; i--) {
            spaces++;
        }
        if (newlinePos > 0 && state.input.charAt(newlinePos - 1) == '\\') {
            backslashPos = newlinePos - 1;
        }
        state.advance();
        if (backslashPos == newlinePos - 1) {
            state.removeTrailingBackslash();
            state.appendNode(new HardBreakNode());
        } else if (spaces >= 2) {
            state.trimTrailingSpaces(spaces);
            state.appendNode(new HardBreakNode());
        } else {
            state.appendNode(new SoftBreakNode());
        }
    }

    private void handleBacktick(ParserState state) {
        int start = state.position;
        int tickLength = 0;
        while (!state.isEnd() && state.peek() == '`') {
            tickLength++;
            state.advance();
        }
        int match = state.findClosingBackticks(tickLength);
        if (match == -1) {
            state.appendText(state.slice(start, state.position));
            return;
        }
        String content = state.slice(state.position, match);
        state.position = match + tickLength;
        state.appendNode(new CodeNode(normalizeCodeSpan(content)));
    }

    private String normalizeCodeSpan(String content) {
        String normalized = content.replace('\n', ' ');
        normalized = normalized.replaceAll("\\s+", " ");
        if (normalized.startsWith(" ") && normalized.endsWith(" ") && normalized.length() > 1) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        return normalized;
    }

    private void handleEscape(ParserState state) {
        if (state.position + 1 >= state.length()) {
            state.appendText("\\");
            state.advance();
            return;
        }
        char next = state.input.charAt(state.position + 1);
        if (isAsciiPunctuation(next) || next == '\n') {
            state.advance();
            if (next == '\n') {
                state.advance();
                state.appendNode(new HardBreakNode());
            } else {
                state.advance();
                state.appendText(String.valueOf(next));
            }
        } else {
            state.appendText("\\");
            state.advance();
        }
    }

    private void handleDelimiterRun(ParserState state, char delimiterChar) {
        int start = state.position;
        while (!state.isEnd() && state.peek() == delimiterChar) {
            state.advance();
        }
        int length = state.position - start;
        if (delimiterChar == '~' && length < 2) {
            state.appendText(repeat(delimiterChar, length));
            return;
        }

        String markerText = state.slice(start, state.position);
        InlineCursor cursor = state.appendTextNode(markerText, false);
        boolean canOpen = canOpen(state.input, start, length, delimiterChar);
        boolean canClose = canClose(state.input, start, state.position, length, delimiterChar);

        if (!canOpen && !canClose) {
            return;
        }

        Delimiter delimiter = new Delimiter(delimiterChar, length, cursor, canOpen, canClose);
        state.pushDelimiter(delimiter);
    }

    private void handleOpenBracket(ParserState state, boolean image) {
        state.advance();
        InlineCursor marker = state.appendTextNode("[", false);
        Bracket bracket = new Bracket(marker, state.lastDelimiter, state.lastBracket, image);
        state.lastBracket = bracket;
    }

    private void handleBang(ParserState state) {
        if (state.position + 1 < state.length() && state.input.charAt(state.position + 1) == '[') {
            state.position += 2;
            InlineCursor marker = state.appendTextNode("[", false);
            Bracket bracket = new Bracket(marker, state.lastDelimiter, state.lastBracket, true);
            state.lastBracket = bracket;
        } else {
            state.appendText("!");
            state.advance();
        }
    }

    private void handleCloseBracket(ParserState state) {
        if (state.lastBracket == null) {
            state.appendText("]");
            state.advance();
            return;
        }

        Bracket bracket = state.lastBracket;
        if (!bracket.active) {
            state.lastBracket = bracket.previous;
            state.appendText("]");
            state.advance();
            return;
        }

        state.advance();

        InlineCursor opener = bracket.marker;
        List<InlineCursor> between = state.cursorsBetween(opener);
        List<InlineNode> content = state.nodesFromCursors(between);

        int saved = state.position;
        LinkTarget target = parseLinkTarget(state);

        if (target == null) {
            state.position = saved;
            state.appendText("]");
            state.lastBracket = bracket.previous;
            return;
        }

        state.removeDelimitersAfter(bracket.previousDelimiter);
        state.lastBracket = bracket.previous;
        bracket.active = false;

        if (bracket.image) {
            String alt = plainText(content);
            InlineNode node = new ImageNode(target.destination(), target.title(), alt);
            state.removeCursors(between);
            state.replaceMarkerWithNode(opener, node);
        } else {
            InlineNode node = new LinkNode(target.destination(), target.title(), content);
            state.removeCursors(between);
            state.replaceMarkerWithNode(opener, node);
        }
    }

    private LinkTarget parseLinkTarget(ParserState state) {
        if (state.isEnd() || state.peek() != '(') {
            return null;
        }
        int pos = state.position + 1;
        pos = skipWhitespace(state.input, pos);
        if (pos >= state.length()) {
            return null;
        }

        ParsedDestination destination = parseDestination(state.input, pos);
        if (destination == null) {
            return null;
        }
        pos = destination.end();
        pos = skipWhitespace(state.input, pos);

        ParsedTitle title = parseTitle(state.input, pos);
        String titleValue = null;
        if (title != null) {
            titleValue = title.value();
            pos = title.end();
            pos = skipWhitespace(state.input, pos);
        }

        if (pos >= state.length() || state.input.charAt(pos) != ')') {
            return null;
        }

        state.position = pos + 1;
        return new LinkTarget(destination.value(), titleValue);
    }

    private void handleAngleBracket(ParserState state) {
        int start = state.position;
        int end = state.findMatchingAngle(start);
        if (end == -1) {
            state.appendText("<");
            state.advance();
            return;
        }
        String content = state.slice(start + 1, end);
        state.position = end + 1;
        if (looksLikeAutolink(content)) {
            String link = content;
            if (isValidUri(link)) {
                state.appendNode(new LinkNode(link, null, List.of(new TextNode(link))));
            } else {
                state.appendText('<' + content + '>');
            }
        } else if (looksLikeEmail(content)) {
            String href = "mailto:" + content.toLowerCase(Locale.ROOT);
            state.appendNode(new LinkNode(href, null, List.of(new TextNode(content))));
        } else {
            state.appendNode(new HtmlNode('<' + content + '>'));
        }
    }

    private void handleEntity(ParserState state) {
        int start = state.position;
        int end = state.findEntityEnd(start + 1);
        if (end == -1) {
            state.appendText("&");
            state.advance();
            return;
        }
        String entity = state.slice(start, end + 1);
        String decoded = decodeHtmlEntity(entity);
        if (decoded == null) {
            state.appendText(entity);
        } else {
            state.appendText(decoded);
        }
        state.position = end + 1;
    }

    private void processDelimiters(ParserState state, Delimiter bottom) {
        Delimiter closer = state.lastDelimiter;
        while (closer != null && closer != bottom) {
            if (!closer.canClose) {
                closer = closer.previous;
                continue;
            }

            char delimiterChar = closer.delimiterChar;
            if (delimiterChar == '~' && closer.length < 2) {
                closer = closer.previous;
                continue;
            }

            Delimiter opener = closer.previous;
            boolean openerFound = false;
            while (opener != null && opener != bottom) {
                if (opener.delimiterChar == delimiterChar && opener.canOpen) {
                    openerFound = true;
                    break;
                }
                opener = opener.previous;
            }

            if (!openerFound) {
                closer = closer.previous;
                continue;
            }

            if (delimiterChar == '_' && isPartOfWord(opener, closer)) {
                closer = closer.previous;
                continue;
            }

            int useDelims;
            if (delimiterChar == '~') {
                useDelims = Math.min(closer.length, opener.length);
                if (useDelims < 2) {
                    closer = closer.previous;
                    continue;
                }
                useDelims = (useDelims / 2) * 2;
            } else {
                if (closer.length >= 2 && opener.length >= 2) {
                    useDelims = 2;
                } else {
                    useDelims = 1;
                }
            }

            InlineNode node;
            List<InlineNode> children = state.takeBetween(opener.cursor, closer.cursor);
            if (delimiterChar == '~') {
                node = new StrikethroughNode(children);
            } else if (useDelims == 2) {
                node = new StrongNode(children);
            } else {
                node = new EmphasisNode(children);
            }

            state.replaceDelimiters(opener, closer, useDelims, node);
            opener.length -= useDelims;
            closer.length -= useDelims;

            if (opener.length == 0) {
                state.removeDelimiter(opener);
            }
            if (closer.length == 0) {
                Delimiter nextCloser = closer.previous;
                state.removeDelimiter(closer);
                closer = nextCloser;
            }
        }
    }

    private boolean canOpen(String input, int start, int length, char delimiter) {
        char prev = start == 0 ? '\0' : input.charAt(start - 1);
        char next = start + length >= input.length() ? '\0' : input.charAt(start + length);
        boolean prevIsWhitespace = isWhitespace(prev);
        boolean prevIsPunctuation = isPunctuation(prev);
        boolean nextIsWhitespace = isWhitespace(next);
        boolean nextIsPunctuation = isPunctuation(next);

        boolean leftFlanking = !nextIsWhitespace && !(nextIsPunctuation && !prevIsWhitespace && !prevIsPunctuation);

        if (delimiter == '_' || delimiter == '~') {
            if (delimiter == '_') {
                return leftFlanking && (!isRightFlanking(prev, next) || prevIsPunctuation || prevIsWhitespace);
            }
            return leftFlanking;
        }
        return leftFlanking;
    }

    private boolean canClose(String input, int start, int end, int length, char delimiter) {
        char prev = start == 0 ? '\0' : input.charAt(start - 1);
        char next = end >= input.length() ? '\0' : input.charAt(end);
        boolean prevIsWhitespace = isWhitespace(prev);
        boolean prevIsPunctuation = isPunctuation(prev);
        boolean nextIsWhitespace = isWhitespace(next);
        boolean nextIsPunctuation = isPunctuation(next);

        boolean rightFlanking = !prevIsWhitespace && !(prevIsPunctuation && !nextIsWhitespace && !nextIsPunctuation);
        if (delimiter == '_') {
            return rightFlanking && (!isLeftFlanking(prev, next) || nextIsPunctuation || nextIsWhitespace);
        }
        if (delimiter == '~') {
            return rightFlanking;
        }
        return rightFlanking;
    }

    private boolean isLeftFlanking(char prev, char next) {
        boolean prevIsWhitespace = isWhitespace(prev);
        boolean prevIsPunctuation = isPunctuation(prev);
        boolean nextIsWhitespace = isWhitespace(next);
        boolean nextIsPunctuation = isPunctuation(next);
        return !nextIsWhitespace && !(nextIsPunctuation && !prevIsWhitespace && !prevIsPunctuation);
    }

    private boolean isRightFlanking(char prev, char next) {
        boolean prevIsWhitespace = isWhitespace(prev);
        boolean prevIsPunctuation = isPunctuation(prev);
        boolean nextIsWhitespace = isWhitespace(next);
        boolean nextIsPunctuation = isPunctuation(next);
        return !prevIsWhitespace && !(prevIsPunctuation && !nextIsWhitespace && !nextIsPunctuation);
    }

    private boolean isPartOfWord(Delimiter opener, Delimiter closer) {
        if (opener.cursor == null || closer.cursor == null) {
            return false;
        }
        InlineNode openerNode = opener.cursor.node;
        InlineNode closerNode = closer.cursor.node;
        if (!(openerNode instanceof TextNode openerText) || !(closerNode instanceof TextNode closerText)) {
            return false;
        }
        String openerString = openerText.text();
        String closerString = closerText.text();
        return isAlphanumeric(openerString.charAt(openerString.length() - 1)) && isAlphanumeric(closerString.charAt(0));
    }

    private boolean looksLikeAutolink(String content) {
        return content.startsWith("http://") || content.startsWith("https://") || content.startsWith("ftp://");
    }

    private boolean looksLikeEmail(String content) {
        int at = content.indexOf('@');
        return at > 0 && at < content.length() - 1 && content.indexOf(' ') == -1;
    }

    private boolean isValidUri(String uri) {
        try {
            new URI(uri);
            return true;
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private int skipWhitespace(String input, int pos) {
        while (pos < input.length() && isWhitespace(input.charAt(pos))) {
            pos++;
        }
        return pos;
    }

    private ParsedDestination parseDestination(String input, int pos) {
        if (pos >= input.length()) {
            return null;
        }
        boolean angle = input.charAt(pos) == '<';
        int start = angle ? pos + 1 : pos;
        StringBuilder builder = new StringBuilder();
        int i = start;
        while (i < input.length()) {
            char ch = input.charAt(i);
            if (angle) {
                if (ch == '>') {
                    return new ParsedDestination(builder.toString(), i + 1);
                }
                if (ch == '\n' || ch == '<') {
                    return null;
                }
                if (ch == '\\' && i + 1 < input.length()) {
                    builder.append(input.charAt(i + 1));
                    i += 2;
                    continue;
                }
            } else {
                if (isWhitespace(ch) || ch == ')') {
                    break;
                }
                if (ch == '\\' && i + 1 < input.length()) {
                    builder.append(input.charAt(i + 1));
                    i += 2;
                    continue;
                }
            }
            builder.append(ch);
            i++;
        }
        if (angle) {
            return null;
        }
        return builder.isEmpty() ? null : new ParsedDestination(builder.toString(), i);
    }

    private ParsedTitle parseTitle(String input, int pos) {
        if (pos >= input.length()) {
            return null;
        }
        char quote = input.charAt(pos);
        if (quote != '"' && quote != '\'' && quote != '(') {
            return null;
        }
        int endChar = quote == '(' ? ')' : quote;
        StringBuilder builder = new StringBuilder();
        int i = pos + 1;
        while (i < input.length()) {
            char ch = input.charAt(i);
            if (ch == endChar) {
                return new ParsedTitle(builder.toString(), i + 1);
            }
            if (ch == '\\' && i + 1 < input.length()) {
                builder.append(input.charAt(i + 1));
                i += 2;
                continue;
            }
            builder.append(ch);
            i++;
        }
        return null;
    }

    private int skipUntil(String input, int pos, char target) {
        while (pos < input.length()) {
            if (input.charAt(pos) == target) {
                return pos;
            }
            pos++;
        }
        return -1;
    }

    private String decodeHtmlEntity(String entity) {
        if (entity.startsWith("&#x") || entity.startsWith("&#X")) {
            try {
                int codePoint = Integer.parseInt(entity.substring(3, entity.length() - 1), 16);
                return new String(Character.toChars(codePoint));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        if (entity.startsWith("&#")) {
            try {
                int codePoint = Integer.parseInt(entity.substring(2, entity.length() - 1));
                return new String(Character.toChars(codePoint));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return HTML_ENTITIES.get(entity);
    }

    private boolean isSpecialChar(char ch) {
        return switch (ch) {
            case '\n', '`', '*', '_', '~', '[', ']', '!', '\\', '&', '<' -> true;
            default -> false;
        };
    }

    private boolean isWhitespace(char ch) {
        return ch == '\0' || Character.isWhitespace(ch);
    }

    private boolean isPunctuation(char ch) {
        return Character.getType(ch) == Character.CONNECTOR_PUNCTUATION
                || Character.getType(ch) == Character.DASH_PUNCTUATION
                || Character.getType(ch) == Character.START_PUNCTUATION
                || Character.getType(ch) == Character.END_PUNCTUATION
                || Character.getType(ch) == Character.INITIAL_QUOTE_PUNCTUATION
                || Character.getType(ch) == Character.FINAL_QUOTE_PUNCTUATION
                || Character.getType(ch) == Character.OTHER_PUNCTUATION
                || Character.getType(ch) == Character.MATH_SYMBOL
                || Character.getType(ch) == Character.CURRENCY_SYMBOL
                || Character.getType(ch) == Character.MODIFIER_SYMBOL
                || Character.getType(ch) == Character.OTHER_SYMBOL;
    }

    private boolean isAsciiPunctuation(char ch) {
        return ch >= 33 && ch <= 126 && isPunctuation(ch);
    }

    private boolean isAlphanumeric(char ch) {
        return Character.isLetterOrDigit(ch);
    }

    private String repeat(char ch, int count) {
        return String.valueOf(ch).repeat(Math.max(0, count));
    }

    private String plainText(List<InlineNode> nodes) {
        StringBuilder builder = new StringBuilder();
        for (InlineNode node : nodes) {
            if (node instanceof TextNode text) {
                builder.append(text.text());
            } else if (node instanceof CodeNode code) {
                builder.append(code.code());
            } else if (node instanceof EmphasisNode emphasis) {
                builder.append(plainText(emphasis.children()));
            } else if (node instanceof StrongNode strong) {
                builder.append(plainText(strong.children()));
            } else if (node instanceof StrikethroughNode strike) {
                builder.append(plainText(strike.children()));
            } else if (node instanceof LinkNode link) {
                builder.append(plainText(link.children()));
            } else if (node instanceof SoftBreakNode) {
                builder.append(' ');
            } else if (node instanceof HardBreakNode) {
                builder.append('\n');
            }
        }
        return builder.toString();
    }

    private static final Map<String, String> HTML_ENTITIES = buildEntities();

    private static Map<String, String> buildEntities() {
        Map<String, String> map = new HashMap<>();
        map.put("&amp;", "&");
        map.put("&lt;", "<");
        map.put("&gt;", ">");
        map.put("&quot;", "\"");
        map.put("&apos;", "'");
        map.put("&nbsp;", "\u00A0");
        return map;
    }

    private record LinkTarget(String destination, String title) {
    }

    private record ParsedDestination(String value, int end) {
    }

    private record ParsedTitle(String value, int end) {
    }

    private static final class ParserState {
        private final String input;
        private final int length;
        private InlineCursor head;
        private InlineCursor tail;
        private int position;
        private Delimiter lastDelimiter;
        private Bracket lastBracket;

        private ParserState(String input) {
            this.input = Objects.requireNonNull(input);
            this.length = input.length();
        }

        private boolean isEnd() {
            return position >= length;
        }

        private int length() {
            return length;
        }

        private char peek() {
            return input.charAt(position);
        }

        private void advance() {
            position++;
        }

        private String slice(int start, int end) {
            return input.substring(start, end);
        }

        private void appendText(String text) {
            if (text.isEmpty()) {
                return;
            }
            if (tail != null && tail.mergeable && tail.node instanceof TextNode existing) {
                tail.node = new TextNode(existing.text() + text);
            } else {
                appendNode(new TextNode(text), true);
            }
        }

        private InlineCursor appendTextNode(String text, boolean mergeable) {
            InlineCursor cursor = new InlineCursor(new TextNode(text), mergeable);
            link(cursor);
            return cursor;
        }

        private void appendNode(InlineNode node) {
            appendNode(node, false);
        }

        private void appendNode(InlineNode node, boolean mergeable) {
            InlineCursor cursor = new InlineCursor(node, mergeable);
            link(cursor);
        }

        private void link(InlineCursor cursor) {
            if (head == null) {
                head = cursor;
                tail = cursor;
            } else {
                tail.next = cursor;
                cursor.previous = tail;
                tail = cursor;
            }
        }

        private List<InlineNode> toList() {
            List<InlineNode> nodes = new ArrayList<>();
            InlineCursor current = head;
            while (current != null) {
                nodes.add(current.node);
                current = current.next;
            }
            return nodes;
        }

        private int findClosingBackticks(int length) {
            int index = position;
            while (index < input.length()) {
                if (input.charAt(index) == '`') {
                    int count = 0;
                    while (index + count < input.length() && input.charAt(index + count) == '`') {
                        count++;
                    }
                    if (count == length) {
                        return index;
                    }
                    index += count;
                } else {
                    index++;
                }
            }
            return -1;
        }

        private int findMatchingAngle(int start) {
            int index = start + 1;
            while (index < input.length()) {
                char ch = input.charAt(index);
                if (ch == '>') {
                    return index;
                }
                if (ch == '<' || ch == '\n') {
                    return -1;
                }
                index++;
            }
            return -1;
        }

        private int findEntityEnd(int pos) {
            int index = pos;
            while (index < input.length() && index - pos <= 32) {
                char ch = input.charAt(index);
                if (ch == ';') {
                    return index;
                }
                if (!Character.isLetterOrDigit(ch) && ch != '#') {
                    return -1;
                }
                index++;
            }
            return -1;
        }

        private void removeTrailingBackslash() {
            InlineCursor current = tail;
            while (current != null) {
                if (current.node instanceof TextNode text) {
                    String value = text.text();
                    if (!value.isEmpty()) {
                        current.node = new TextNode(value.substring(0, value.length() - 1));
                        if (((TextNode) current.node).text().isEmpty()) {
                            removeCursor(current);
                        }
                        break;
                    }
                }
                current = current.previous;
            }
        }

        private void trimTrailingSpaces(int count) {
            int remaining = count;
            InlineCursor current = tail;
            while (current != null && remaining > 0) {
                if (current.node instanceof TextNode text) {
                    String value = text.text();
                    int i = value.length() - 1;
                    while (i >= 0 && value.charAt(i) == ' ' && remaining > 0) {
                        i--;
                        remaining--;
                    }
                    String newValue = value.substring(0, i + 1);
                    current.node = new TextNode(newValue);
                    if (newValue.isEmpty()) {
                        InlineCursor prev = current.previous;
                        removeCursor(current);
                        current = prev;
                        continue;
                    }
                    break;
                }
                current = current.previous;
            }
        }

        private List<InlineCursor> cursorsBetween(InlineCursor opener) {
            List<InlineCursor> cursors = new ArrayList<>();
            InlineCursor current = opener.next;
            while (current != null) {
                cursors.add(current);
                current = current.next;
            }
            return cursors;
        }

        private List<InlineNode> nodesFromCursors(List<InlineCursor> cursors) {
            List<InlineNode> nodes = new ArrayList<>(cursors.size());
            for (InlineCursor cursor : cursors) {
                nodes.add(cursor.node);
            }
            return nodes;
        }

        private void removeCursors(List<InlineCursor> cursors) {
            for (InlineCursor cursor : cursors) {
                removeCursor(cursor);
            }
        }

        private void replaceMarkerWithNode(InlineCursor marker, InlineNode node) {
            InlineCursor newCursor = new InlineCursor(node, false);
            InlineCursor prev = marker.previous;
            InlineCursor next = marker.next;
            if (prev != null) {
                prev.next = newCursor;
                newCursor.previous = prev;
            } else {
                head = newCursor;
            }
            if (next != null) {
                next.previous = newCursor;
                newCursor.next = next;
            } else {
                tail = newCursor;
            }
        }

        private List<InlineNode> takeBetween(InlineCursor opener, InlineCursor closer) {
            List<InlineNode> nodes = new ArrayList<>();
            InlineCursor current = opener.next;
            while (current != null && current != closer) {
                nodes.add(current.node);
                current = current.next;
            }
            return nodes;
        }

        private void replaceDelimiters(Delimiter opener, Delimiter closer, int useDelims, InlineNode node) {
            adjustDelimiterText(opener.cursor, useDelims, true);
            adjustDelimiterText(closer.cursor, useDelims, false);

            InlineCursor openerCursor = opener.cursor;
            InlineCursor closerCursor = closer.cursor;

            InlineCursor current = openerCursor.next;
            List<InlineCursor> between = new ArrayList<>();
            while (current != null && current != closerCursor) {
                between.add(current);
                current = current.next;
            }
            for (InlineCursor cursor : between) {
                removeCursor(cursor);
            }

            InlineCursor newCursor = new InlineCursor(node, false);
            InlineCursor prev = openerCursor;
            InlineCursor next = closerCursor;
            prev.next = newCursor;
            newCursor.previous = prev;
            newCursor.next = next;
            next.previous = newCursor;

            if (((TextNode) openerCursor.node).text().isEmpty()) {
                removeCursor(openerCursor);
            }
            if (((TextNode) closerCursor.node).text().isEmpty()) {
                removeCursor(closerCursor);
            }
        }

        private void adjustDelimiterText(InlineCursor cursor, int useDelims, boolean opener) {
            if (!(cursor.node instanceof TextNode text)) {
                return;
            }
            String value = text.text();
            String newValue = opener ? value.substring(useDelims) : value.substring(0, value.length() - useDelims);
            cursor.node = new TextNode(newValue);
        }

        private void removeCursor(InlineCursor cursor) {
            InlineCursor prev = cursor.previous;
            InlineCursor next = cursor.next;
            if (prev != null) {
                prev.next = next;
            } else {
                head = next;
            }
            if (next != null) {
                next.previous = prev;
            } else {
                tail = prev;
            }
        }

        private void pushDelimiter(Delimiter delimiter) {
            if (lastDelimiter != null) {
                lastDelimiter.next = delimiter;
                delimiter.previous = lastDelimiter;
            }
            lastDelimiter = delimiter;
        }

        private void removeDelimiter(Delimiter delimiter) {
            Delimiter prev = delimiter.previous;
            Delimiter next = delimiter.next;
            if (prev != null) {
                prev.next = next;
            }
            if (next != null) {
                next.previous = prev;
            }
            if (lastDelimiter == delimiter) {
                lastDelimiter = prev;
            }
        }

        private void removeDelimitersAfter(Delimiter delimiter) {
            Delimiter current = lastDelimiter;
            while (current != null && current != delimiter) {
                Delimiter prev = current.previous;
                removeDelimiter(current);
                current = prev;
            }
        }
    }

    private static final class InlineCursor {
        private InlineNode node;
        private InlineCursor previous;
        private InlineCursor next;
        private final boolean mergeable;

        private InlineCursor(InlineNode node, boolean mergeable) {
            this.node = node;
            this.mergeable = mergeable;
        }
    }

    private static final class Delimiter {
        private final char delimiterChar;
        private int length;
        private final InlineCursor cursor;
        private final boolean canOpen;
        private final boolean canClose;
        private Delimiter previous;
        private Delimiter next;

        private Delimiter(char delimiterChar, int length, InlineCursor cursor, boolean canOpen, boolean canClose) {
            this.delimiterChar = delimiterChar;
            this.length = length;
            this.cursor = cursor;
            this.canOpen = canOpen;
            this.canClose = canClose;
        }
    }

    private static final class Bracket {
        private final InlineCursor marker;
        private final Delimiter previousDelimiter;
        private final Bracket previous;
        private final boolean image;
        private boolean active = true;

        private Bracket(InlineCursor marker, Delimiter previousDelimiter, Bracket previous, boolean image) {
            this.marker = marker;
            this.previousDelimiter = previousDelimiter;
            this.previous = previous;
            this.image = image;
        }
    }
}
