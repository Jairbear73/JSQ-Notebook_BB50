package com.jsq.notebook.ui;

import com.jsq.notebook.model.AppSettings;
import com.jsq.notebook.model.Page;
import com.jsq.notebook.storage.AttachmentStorageManager;
import com.jsq.notebook.storage.NotebookStoreManager;
import com.jsq.notebook.util.StringUtils;
import net.rim.device.api.system.Bitmap;
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.FieldChangeListener;
import net.rim.device.api.ui.Font;
import net.rim.device.api.ui.Manager;
import net.rim.device.api.ui.XYRect;
import net.rim.device.api.ui.component.BitmapField;
import net.rim.device.api.ui.component.ButtonField;
import net.rim.device.api.ui.component.CheckboxField;
import net.rim.device.api.ui.component.LabelField;
import net.rim.device.api.ui.component.SeparatorField;

import java.util.Vector;

/**
 * Parses markdown-style markup, tables, checklists, callouts, and inline media
 * into rich BlackBerry UI fields for fluid, high-performance rendering in View
 * Mode.
 * Fully supports Dark Mode theme reversals for color-sensitive View Mode.
 */
public class RichTextParser {

    private static Font baseFont;
    private static Font h1Font;
    private static Font h2Font;
    private static Font h3Font;
    private static Font h4Font;
    private static Font h5Font;
    private static Font h6Font;
    private static Font boldFont;
    private static Font italicFont;
    private static Font boldItalicFont;
    private static Font monoFont;

    // Pre-cached derived fonts to eliminate runtime allocation during rendering
    private static Font h1Italic;
    private static Font h1BoldItalic;
    private static Font h2Italic;
    private static Font h2BoldItalic;
    private static Font h3Italic;
    private static Font h3BoldItalic;
    private static Font h4Italic;
    private static Font h4BoldItalic;
    private static Font h5Italic;
    private static Font h5BoldItalic;
    private static Font h6Bold;
    private static int SCREEN_WIDTH;

    static {
        baseFont = Font.getDefault();
        int baseH = baseFont.getHeight();
        h1Font = baseFont.derive(Font.BOLD, baseH + 6, net.rim.device.api.ui.Ui.UNITS_px);
        h2Font = baseFont.derive(Font.BOLD, baseH + 3, net.rim.device.api.ui.Ui.UNITS_px);
        h3Font = baseFont.derive(Font.BOLD, baseH + 1, net.rim.device.api.ui.Ui.UNITS_px);
        h4Font = baseFont.derive(Font.BOLD, baseH, net.rim.device.api.ui.Ui.UNITS_px);
        h5Font = baseFont.derive(Font.BOLD, Math.max(9, baseH - 1), net.rim.device.api.ui.Ui.UNITS_px);
        h6Font = baseFont.derive(Font.BOLD | Font.ITALIC, Math.max(8, baseH - 2), net.rim.device.api.ui.Ui.UNITS_px);
        boldFont = baseFont.derive(Font.BOLD);
        italicFont = baseFont.derive(Font.ITALIC);
        boldItalicFont = baseFont.derive(Font.BOLD | Font.ITALIC);
        monoFont = baseFont.derive(Font.PLAIN, Math.max(9, baseH - 2), net.rim.device.api.ui.Ui.UNITS_px);

        h1Italic = h1Font.derive(Font.ITALIC);
        h1BoldItalic = h1Font.derive(Font.BOLD | Font.ITALIC);
        h2Italic = h2Font.derive(Font.ITALIC);
        h2BoldItalic = h2Font.derive(Font.BOLD | Font.ITALIC);
        h3Italic = h3Font.derive(Font.ITALIC);
        h3BoldItalic = h3Font.derive(Font.BOLD | Font.ITALIC);
        h4Italic = h4Font.derive(Font.ITALIC);
        h4BoldItalic = h4Font.derive(Font.BOLD | Font.ITALIC);
        h5Italic = h5Font.derive(Font.ITALIC);
        h5BoldItalic = h5Font.derive(Font.BOLD | Font.ITALIC);
        h6Bold = h6Font.derive(Font.BOLD);

        SCREEN_WIDTH = Graphics.getScreenWidth();
    }

    /**
     * Splits a string of text into wrapped lines that each fit within maxWidth using the given Font.
     * Breaks cleanly on word boundaries (spaces), or splits long words by character if needed.
     * Optimized O(N) word measurement avoids candidate string allocations and repeated full-line re-measurements.
     */
    public static Vector wrapText(String text, Font font, int maxWidth) {
        Vector lines = new Vector();
        if (text == null || text.length() == 0) {
            lines.addElement("");
            return lines;
        }
        if (maxWidth <= 20) {
            maxWidth = 20;
        }

        if (font.getAdvance(text) <= maxWidth) {
            lines.addElement(text);
            return lines;
        }

        Vector rawWords = StringUtils.split(text, ' ');
        StringBuffer currentLine = new StringBuffer();
        int currentLineWidth = 0;
        int spaceWidth = font.getAdvance(" ");
        int numWords = rawWords.size();

        for (int i = 0; i < numWords; i++) {
            String word = (String) rawWords.elementAt(i);
            int wordLen = word.length();
            if (wordLen == 0) {
                continue;
            }
            int wordWidth = font.getAdvance(word);

            if (currentLine.length() == 0) {
                if (wordWidth <= maxWidth) {
                    currentLine.append(word);
                    currentLineWidth = wordWidth;
                } else {
                    int start = 0;
                    for (int c = 1; c <= wordLen; c++) {
                        String sub = word.substring(start, c);
                        if (font.getAdvance(sub) > maxWidth && c > start + 1) {
                            lines.addElement(word.substring(start, c - 1));
                            start = c - 1;
                        }
                    }
                    if (start < wordLen) {
                        String rem = word.substring(start);
                        currentLine.append(rem);
                        currentLineWidth = font.getAdvance(rem);
                    }
                }
            } else {
                if (currentLineWidth + spaceWidth + wordWidth <= maxWidth) {
                    currentLine.append(' ').append(word);
                    currentLineWidth += spaceWidth + wordWidth;
                } else {
                    lines.addElement(currentLine.toString());
                    currentLine = new StringBuffer();
                    if (wordWidth <= maxWidth) {
                        currentLine.append(word);
                        currentLineWidth = wordWidth;
                    } else {
                        int start = 0;
                        for (int c = 1; c <= wordLen; c++) {
                            String sub = word.substring(start, c);
                            if (font.getAdvance(sub) > maxWidth && c > start + 1) {
                                lines.addElement(word.substring(start, c - 1));
                                start = c - 1;
                            }
                        }
                        if (start < wordLen) {
                            String rem = word.substring(start);
                            currentLine.append(rem);
                            currentLineWidth = font.getAdvance(rem);
                        } else {
                            currentLineWidth = 0;
                        }
                    }
                }
            }
        }

        if (currentLine.length() > 0) {
            lines.addElement(currentLine.toString());
        }
        if (lines.size() == 0) {
            lines.addElement("");
        }
        return lines;
    }

    /**
     * Parses notes content with live page task update support and Dark Mode
     * rendering.
     */
    public static void renderToManager(final Page page, String notes, Manager targetManager,
            final Runnable onNotesChangedCallback) {
        if (notes == null || notes.trim().length() == 0) {
            ThemedLabelField empty = new ThemedLabelField("No notes content.", italicFont, LabelField.FOCUSABLE,
                    0x7F8C8D, 0x94A3B8);
            targetManager.add(empty);
            return;
        }

        Vector lines = StringUtils.splitLines(notes);
        int lineCount = lines.size();

        int screenWidth = Graphics.getScreenWidth();
        int maxImageWidth = screenWidth - 30;

        final AttachmentStorageManager storage = AttachmentStorageManager.getInstance();

        for (int i = 0; i < lineCount; i++) {
            String line = (String) lines.elementAt(i);
            String trimmed = line.trim();

            if (trimmed.length() == 0) {
                // Spacer
                ThemedLabelField spacer = new ThemedLabelField(" ", baseFont, LabelField.FOCUSABLE, 0x000000, 0xF1F5F9);
                spacer.srcLine = i;
                targetManager.add(spacer);
                continue;
            }

            int leadingSpaces = 0;
            int lineLen = line.length();
            while (leadingSpaces < lineLen) {
                char c = line.charAt(leadingSpaces);
                if (c == ' ') {
                    leadingSpaces++;
                } else if (c == '\t') {
                    leadingSpaces += 2;
                } else {
                    break;
                }
            }
            int listLevel = (leadingSpaces / 2) + 1;

            // HTML Comments: <!-- ... -->
            if (trimmed.startsWith("<!--")) {
                while (i < lineCount) {
                    String commentLine = ((String) lines.elementAt(i)).trim();
                    if (commentLine.indexOf("-->") >= 0) {
                        break;
                    }
                    i++;
                }
                continue;
            }

            // Setext-style Headings: line followed by === or ---
            if (i + 1 < lineCount && trimmed.length() > 0 && !trimmed.startsWith("|") && !trimmed.startsWith("#") && !isTableSeparatorRow(trimmed)) {
                String nextLineTrimmed = ((String) lines.elementAt(i + 1)).trim();
                if (nextLineTrimmed.startsWith("===") && nextLineTrimmed.length() >= 3) {
                    renderStyledHeading(targetManager, trimmed, h1Font, 0x1A5276, 0x90CDF4, i, true);
                    i++;
                    continue;
                } else if (nextLineTrimmed.startsWith("---") && nextLineTrimmed.length() >= 3 && !nextLineTrimmed.endsWith("|")) {
                    renderStyledHeading(targetManager, trimmed, h2Font, 0x2C3E50, 0xCBD5E1, i, false);
                    i++;
                    continue;
                }
            }

            // 1. Multiline Code Block: ```...```
            if (trimmed.startsWith("```")) {
                Vector codeLines = new Vector();
                int startLine = i;
                while (i + 1 < lineCount) {
                    i++;
                    String nextLine = (String) lines.elementAt(i);
                    if (nextLine.trim().startsWith("```")) {
                        break;
                    }
                    codeLines.addElement(nextLine);
                }
                CodeBlockField cbf = new CodeBlockField(codeLines);
                cbf.srcLine = startLine;
                targetManager.add(cbf);
                continue;
            }

            // 2. Markdown Table: | Col 1 | Col 2 |
            if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                Vector tableLines = new Vector();
                int startLine = i;
                tableLines.addElement(trimmed);
                while (i + 1 < lineCount) {
                    String nextLine = ((String) lines.elementAt(i + 1)).trim();
                    if ((nextLine.startsWith("|") && nextLine.endsWith("|")) || isTableSeparatorRow(nextLine)) {
                        tableLines.addElement(nextLine);
                        i++;
                    } else {
                        break;
                    }
                }
                renderTableBlock(page, targetManager, tableLines, startLine, onNotesChangedCallback);
                continue;
            }

            // 3. Horizontal Rule: ---, ***, ___
            if (trimmed.equals("---") || trimmed.equals("***") || trimmed.equals("___")) {
                targetManager.add(new ThemedSeparatorField());
                continue;
            }

            // 4. Headings (with Light / Dark mode intensity reversals)
            if (trimmed.startsWith("###### ")) {
                renderStyledHeading(targetManager, trimmed.substring(7), h6Font, 0x7F8C8D, 0x94A3B8, i, false);
                continue;
            } else if (trimmed.startsWith("##### ")) {
                renderStyledHeading(targetManager, trimmed.substring(6), h5Font, 0x64748B, 0xCBD5E1, i, false);
                continue;
            } else if (trimmed.startsWith("#### ")) {
                renderStyledHeading(targetManager, trimmed.substring(5), h4Font, 0x5D6D7E, 0x94A3B8, i, false);
                continue;
            } else if (trimmed.startsWith("### ")) {
                renderStyledHeading(targetManager, trimmed.substring(4), h3Font, 0x34495E, 0xE2E8F0, i, false);
                continue;
            } else if (trimmed.startsWith("## ")) {
                renderStyledHeading(targetManager, trimmed.substring(3), h2Font, 0x2C3E50, 0xCBD5E1, i, false);
                continue;
            } else if (trimmed.startsWith("# ")) {
                renderStyledHeading(targetManager, trimmed.substring(2), h1Font, 0x1A5276, 0x90CDF4, i, true);
                continue;
            }

            // 5. To-Do Checklist Item: [ ] / [x] / - [ ] / * [ ] / + [ ] / > [ ]
            if (isTaskItem(trimmed)) {
                renderTaskItem(targetManager, page, trimmed, i, onNotesChangedCallback, leadingSpaces);
                continue;
            }

            // 6. Purple Callout: * callout OR Alert Banner (* [!NOTE], > [!NOTE], etc.)
            if (isCalloutItem(trimmed) || isAlertStart(trimmed)) {
                Vector calloutLines = new Vector();
                int startLine = i;
                calloutLines.addElement(stripCalloutPrefix(trimmed));
                boolean currentIsAlert = isAlertStart(trimmed);
                while (i + 1 < lineCount) {
                    String nextLine = ((String) lines.elementAt(i + 1)).trim();
                    if (isAlertStart(nextLine)) {
                        // Start of a new distinct alert banner, don't bundle into this one!
                        break;
                    }
                    if (isCalloutItem(nextLine) || (currentIsAlert && nextLine.startsWith(">"))) {
                        calloutLines.addElement(stripCalloutPrefix(nextLine));
                        i++;
                    } else {
                        break;
                    }
                }
                BlockquoteField bqf = new BlockquoteField(calloutLines);
                bqf.srcLine = startLine;
                targetManager.add(bqf);
                continue;
            }

            // 7. Numbered List: 1. / 2. / 10.
            if (isNumberedListItem(trimmed)) {
                StringBuffer sb = new StringBuffer();
                for (int s = 0; s < listLevel * 2; s++) {
                    sb.append(' ');
                }
                sb.append(trimmed);
                renderStyledLine(targetManager, sb.toString(), i);
                continue;
            }

            // 8. Bullet List: • / - / + / >
            if (isBulletItem(trimmed)) {
                String content = trimmed.substring(1).trim();
                StringBuffer sb = new StringBuffer();
                for (int s = 0; s < listLevel * 2; s++) {
                    sb.append(' ');
                }
                sb.append('\u2022');
                if (content.length() > 0) {
                    sb.append(' ').append(content);
                }
                renderStyledLine(targetManager, sb.toString(), i);
                continue;
            }

            // 9. OneNote Note Tags: [!], [?], [*], [TODO], [IDEA]
            if (isTagLine(trimmed)) {
                renderTagLine(targetManager, trimmed, i);
                continue;
            }

            // 10. Standalone Markdown Hyperlink: [label](url)
            if (trimmed.startsWith("[") && trimmed.endsWith(")") && trimmed.indexOf("](") > 0) {
                int mid = trimmed.indexOf("](");
                final String linkText = trimmed.substring(1, mid).trim();
                final String linkUrl = trimmed.substring(mid + 2, trimmed.length() - 1).trim();
                ButtonField linkBtn = new ButtonField("[Web Link] " + linkText,
                        ButtonField.CONSUME_CLICK | Field.FIELD_HCENTER);
                linkBtn.setChangeListener(new FieldChangeListener() {
                    public void fieldChanged(Field field, int context) {
                        storage.openFileExternally(linkUrl);
                    }
                });
                targetManager.add(linkBtn);
                continue;
            }

            // 11. Standalone Raw URL
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                final String rawUrl = trimmed;
                ButtonField linkBtn = new ButtonField("[Open Webpage] " + rawUrl,
                        ButtonField.CONSUME_CLICK | Field.FIELD_HCENTER);
                linkBtn.setChangeListener(new FieldChangeListener() {
                    public void fieldChanged(Field field, int context) {
                        storage.openFileExternally(rawUrl);
                    }
                });
                targetManager.add(linkBtn);
                continue;
            }

            // 12. Standalone image block: [image: ...] or ![alt](file)
            if (trimmed.startsWith("![") && trimmed.indexOf("](") > 0 && trimmed.endsWith(")")) {
                int mid = trimmed.indexOf("](");
                String imgPath = trimmed.substring(mid + 2, trimmed.length() - 1).trim();
                renderImage(targetManager, storage, imgPath, maxImageWidth);
                continue;
            } else if (trimmed.toLowerCase().startsWith("[image:") && trimmed.endsWith("]")) {
                String imgName = trimmed.substring(7, trimmed.length() - 1).trim();
                renderImage(targetManager, storage, imgName, maxImageWidth);
                continue;
            }

            // 13. Standalone file / attachment block
            if ((trimmed.toLowerCase().startsWith("[attachment:") || trimmed.toLowerCase().startsWith("[file:"))
                    && trimmed.endsWith("]")) {
                int colon = trimmed.indexOf(':');
                String attRef = trimmed.substring(colon + 1, trimmed.length() - 1).trim();
                renderAttachment(targetManager, storage, attRef);
                continue;
            }

            // 14. Mixed inline image placeholder
            if (trimmed.toLowerCase().indexOf("[image:") >= 0) {
                renderMixedLine(targetManager, storage, line, maxImageWidth);
                continue;
            }

            // 15. Regular styled paragraph line
            renderStyledLine(targetManager, line, i);
        }
    }

    // ==========================================
    // Custom Themed Components
    // ==========================================
    private static void drawCaret(Graphics g, int cx, int y, int charW, int fontH,
            boolean onChar, String chStr, Font font) {
        boolean dark = AppSettings.getInstance().isDarkMode();
        g.setColor(dark ? 0x9999AA : 0x888888);
        if (onChar) {
            int w = Math.max(2, charW);
            g.fillRect(cx, y, w, fontH);
            if (chStr != null && font != null) {
                g.setColor(dark ? 0x000000 : 0xFFFFFF);
                g.setFont(font);
                g.drawText(chStr, cx, y);
            }
        } else {
            g.fillRect(cx, y, 2, fontH);
        }
    }

    public static class ThemedLabelField extends LabelField {
        private int lightColor;
        private int darkColor;
        private Vector wrappedLines;
        private int cachedHeight = 0;
        private int focusedLine = 0;
        /**
         * Source line index in the notes string this field was rendered from (-1 if
         * unknown).
         */
        public int srcLine = -1;
        public int cursorCol = 0;

        public ThemedLabelField(String text, Font font, int lightColor, int darkColor) {
            super(text, LabelField.FOCUSABLE);
            if (font != null) {
                setFont(font);
            }
            this.lightColor = lightColor;
            this.darkColor = darkColor;
        }

        public ThemedLabelField(String text, Font font, long style, int lightColor, int darkColor) {
            super(text, style | LabelField.FOCUSABLE);
            if (font != null) {
                setFont(font);
            }
            this.lightColor = lightColor;
            this.darkColor = darkColor;
        }

        public int getPreferredHeight() {
            if (cachedHeight > 0 && (getStyle() & Field.FIELD_HCENTER) == 0) {
                return cachedHeight;
            }
            return super.getPreferredHeight();
        }

        protected void layout(int width, int height) {
            if ((getStyle() & Field.FIELD_HCENTER) != 0) {
                super.layout(width, height);
                return;
            }
            Font f = getFont();
            if (f == null) f = baseFont;
            int fontH = f.getHeight();
            String text = getText();
            int wrapW = width > 20 ? width : Graphics.getScreenWidth();
            wrappedLines = wrapText(text, f, wrapW);
            if (wrappedLines.size() == 0) {
                wrappedLines.addElement("");
            }
            cachedHeight = wrappedLines.size() * fontH;
            setExtent(width, cachedHeight);
        }

        private int getLineCount() {
            return (wrappedLines != null && wrappedLines.size() > 0) ? wrappedLines.size() : 1;
        }

        private String getVisualLine(int l) {
            if (wrappedLines != null && l >= 0 && l < wrappedLines.size()) {
                return (String) wrappedLines.elementAt(l);
            }
            return getText();
        }

        private int getLineLen(int l) {
            String s = getVisualLine(l);
            return s != null ? s.length() : 0;
        }

        protected void onFocus(int direction) {
            super.onFocus(direction);
            int numLines = getLineCount();
            if (direction > 0) {
                focusedLine = 0;
                cursorCol = 0;
            } else if (direction < 0) {
                focusedLine = numLines - 1;
                cursorCol = getLineLen(focusedLine);
            }
            if (getScreen() != null) {
                invalidate();
            }
        }

        protected void onUnfocus() {
            super.onUnfocus();
            if (getScreen() != null) {
                invalidate();
            }
        }

        public int getTotalCharOffset() {
            int offset = 0;
            for (int l = 0; l < focusedLine; l++) {
                offset += getLineLen(l) + 1;
            }
            offset += cursorCol;
            return offset;
        }

        public void setTotalCharOffset(int col) {
            int numLines = getLineCount();
            int remaining = Math.max(0, col);
            for (int l = 0; l < numLines; l++) {
                int len = getLineLen(l);
                if (remaining <= len || l == numLines - 1) {
                    focusedLine = l;
                    cursorCol = Math.max(0, Math.min(remaining, len));
                    if (getScreen() != null) {
                        ensureCursorVisible();
                        invalidate();
                    }
                    return;
                }
                remaining -= (len + 1);
            }
        }

        protected boolean navigationMovement(int dx, int dy, int status, int time) {
            if ((getStyle() & Field.FIELD_HCENTER) != 0) {
                return super.navigationMovement(dx, dy, status, time);
            }
            int numLines = getLineCount();
            if (dy > 0) {
                if (focusedLine < numLines - 1) {
                    focusedLine++;
                    int maxCol = getLineLen(focusedLine);
                    if (cursorCol > maxCol) cursorCol = maxCol;
                    invalidate();
                    ensureCursorVisible();
                    return true;
                }
            } else if (dy < 0) {
                if (focusedLine > 0) {
                    focusedLine--;
                    int maxCol = getLineLen(focusedLine);
                    if (cursorCol > maxCol) cursorCol = maxCol;
                    invalidate();
                    ensureCursorVisible();
                    return true;
                }
            }
            if (dx > 0) {
                int maxCol = getLineLen(focusedLine);
                if (cursorCol < maxCol) {
                    cursorCol = Math.min(cursorCol + dx, maxCol);
                    invalidate();
                    ensureCursorVisible();
                    return true;
                } else if (focusedLine < numLines - 1) {
                    focusedLine++;
                    cursorCol = 0;
                    invalidate();
                    ensureCursorVisible();
                    return true;
                }
            } else if (dx < 0) {
                if (cursorCol > 0) {
                    cursorCol = Math.max(cursorCol + dx, 0);
                    invalidate();
                    ensureCursorVisible();
                    return true;
                } else if (focusedLine > 0) {
                    focusedLine--;
                    cursorCol = getLineLen(focusedLine);
                    invalidate();
                    ensureCursorVisible();
                    return true;
                }
            }
            return super.navigationMovement(dx, dy, status, time);
        }

        private void ensureCursorVisible() {
            Font f = getFont();
            if (f == null) f = baseFont;
            int fontH = f.getHeight();
            int y = focusedLine * fontH;
            String line = getVisualLine(focusedLine);
            int cx = 0;
            if (line != null && cursorCol > 0) {
                int col = Math.min(cursorCol, line.length());
                cx = f.getAdvance(line.substring(0, col));
            }
            net.rim.device.api.ui.Screen scr = getScreen();
            if (scr != null) {
                scr.ensureRegionVisible(this, cx, y, 4, fontH);
            }
        }

        public void getFocusRect(XYRect rect) {
            if ((getStyle() & Field.FIELD_HCENTER) != 0) {
                super.getFocusRect(rect);
                return;
            }
            Font f = getFont();
            int fontH = f != null ? f.getHeight() : baseFont.getHeight();
            rect.set(0, focusedLine * fontH, getWidth(), fontH);
        }

        protected void paint(Graphics g) {
            boolean dark = AppSettings.getInstance().isDarkMode();
            g.setColor(dark ? darkColor : lightColor);
            if ((getStyle() & Field.FIELD_HCENTER) != 0 || wrappedLines == null) {
                super.paint(g);
                return;
            }
            Font f = getFont();
            if (f == null) f = baseFont;
            g.setFont(f);
            int fontH = f.getHeight();
            int y = 0;
            XYRect clip = g.getClippingRect();
            int clipY = clip != null ? clip.y : 0;
            int clipBottom = clip != null ? (clip.y + clip.height) : 32000;
            int count = wrappedLines.size();
            for (int i = 0; i < count; i++) {
                if (y + fontH < clipY) {
                    y += fontH;
                    continue;
                }
                if (y > clipBottom) {
                    break;
                }
                String l = (String) wrappedLines.elementAt(i);
                g.drawText(l, 0, y);
                y += fontH;
            }
        }

        protected void drawFocus(Graphics g, boolean on) {
            if (on) {
                Font f = getFont();
                if (f == null) f = baseFont;
                int fontH = f.getHeight();
                int y;
                String text;
                if ((getStyle() & Field.FIELD_HCENTER) != 0) {
                    y = (getHeight() - fontH) / 2;
                    if (y < 0) y = 0;
                    text = getText();
                } else {
                    y = focusedLine * fontH;
                    text = getVisualLine(focusedLine);
                }
                int cx = 0;
                int charW = 0;
                boolean onChar = false;
                String chStr = null;
                if (text != null) {
                    int len = text.length();
                    int col = Math.max(0, Math.min(cursorCol, len));
                    if (col > 0) {
                        cx = f.getAdvance(text.substring(0, col));
                    }
                    if (col < len) {
                        onChar = true;
                        chStr = text.substring(col, col + 1);
                        charW = f.getAdvance(chStr);
                    }
                }
                drawCaret(g, cx, y, charW, fontH, onChar, chStr, f);
            }
        }
    }

    public static class ThemedCheckboxField extends CheckboxField {
        public int srcLine = -1;

        public ThemedCheckboxField(String label, boolean checked) {
            super(label, checked);
        }

        protected void paint(Graphics g) {
            if (AppSettings.getInstance().isDarkMode()) {
                g.setColor(0xF1F5F9);
            }
            super.paint(g);
        }
    }

    public static class ThemedSeparatorField extends SeparatorField {
        protected void paint(Graphics g) {
            if (AppSettings.getInstance().isDarkMode()) {
                g.setColor(0x334155);
                g.drawLine(0, getHeight() / 2, getWidth(), getHeight() / 2);
            } else {
                super.paint(g);
            }
        }
    }

    // ==========================================
    // Table Rendering
    // ==========================================
    private static void renderTableBlock(final Page page, Manager targetManager, Vector tableLines, int startLine, final Runnable onNotesChangedCallback) {
        if (tableLines == null || tableLines.size() == 0) {
            return;
        }

        Vector allRows = new Vector();
        Vector isHeaderFlags = new Vector();
        Vector rowSourceLines = new Vector();
        int maxCols = 0;

        boolean firstRowSeen = false;
        boolean lastRowWasHeader = false;
        boolean nextRowIsHeader = false;

        for (int k = 0; k < tableLines.size(); k++) {
            String rowStr = (String) tableLines.elementAt(k);
            int currentSourceLine = startLine + k;

            if (isTableSeparatorRow(rowStr)) {
                if (lastRowWasHeader) {
                    lastRowWasHeader = false;
                } else {
                    nextRowIsHeader = true;
                }
                continue;
            }

            Vector cells = parseTableRow(rowStr);
            if (cells.size() > maxCols) {
                maxCols = cells.size();
            }

            boolean isHdr = false;
            if (!firstRowSeen) {
                isHdr = true;
                firstRowSeen = true;
                lastRowWasHeader = true;
            } else if (nextRowIsHeader) {
                isHdr = true;
                nextRowIsHeader = false;
                lastRowWasHeader = true;
            } else {
                isHdr = false;
                lastRowWasHeader = false;
            }

            allRows.addElement(cells);
            isHeaderFlags.addElement(isHdr ? Boolean.TRUE : Boolean.FALSE);
            rowSourceLines.addElement(new Integer(currentSourceLine));
        }

        if (maxCols > 0 && allRows.size() > 0) {
            TableField tf = new TableField(page, allRows, isHeaderFlags, rowSourceLines, maxCols, onNotesChangedCallback);
            tf.srcLine = startLine;
            targetManager.add(tf);
        }
    }

    public static boolean isTableSeparatorRow(String row) {
        if (row == null) {
            return false;
        }
        String trimmed = row.trim();
        if (trimmed.length() == 0) {
            return false;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c != '|' && c != '-' && c != ':' && c != ' ') {
                return false;
            }
        }
        return true;
    }

    private static Vector parseTableRow(String row) {
        Vector cells = new Vector();
        int start = 0;
        if (row.startsWith("|")) {
            start = 1;
        }
        int end = row.length();
        if (row.endsWith("|")) {
            end = row.length() - 1;
        }
        if (start < end) {
            String inner = row.substring(start, end);
            Vector raw = StringUtils.split(inner, '|');
            for (int i = 0; i < raw.size(); i++) {
                String c = ((String) raw.elementAt(i)).trim();
                if (TableField.isCellCheckbox(c)) {
                    String label = TableField.getCellCheckboxLabel(c);
                    String prefix = TableField.isCellCheckboxChecked(c) ? "[x]" : "[ ]";
                    // Keep label raw so table paint can render inline formatting
                    cells.addElement(prefix + (label.length() > 0 ? " " + label : ""));
                } else {
                    // Keep raw markup; TableField.paint() will parse and render it styled
                    cells.addElement(c);
                }
            }
        }
        return cells;
    }

    public static class TableField extends Field {
        private Page page;
        private Runnable onNotesChangedCallback;
        private Vector rows; // Vector of Vectors of Strings (cell text)
        private Vector isHeaderFlags; // Vector of Boolean (true if row is a header)
        private Vector rowSourceLines; // Vector of Integer (source line index in page.getNotes())
        private int colCount;
        private int totalHeight;
        private int[] colWidths;
        private int[] rowHeights;
        private int[] rowY;
        private Vector[][] wrappedCells; // wrappedCells[r][c] = Vector of String lines
        private int focusedRow = 0;
        private int focusedCol = 0;
        /**
         * Source line index in the notes string this field was rendered from (-1 if
         * unknown).
         */
        public int srcLine = -1;

        public TableField(Page page, Vector rows, Vector isHeaderFlags, Vector rowSourceLines, int colCount, Runnable callback) {
            super(Field.FOCUSABLE);
            this.page = page;
            this.rows = rows != null ? rows : new Vector();
            this.isHeaderFlags = isHeaderFlags != null ? isHeaderFlags : new Vector();
            this.rowSourceLines = rowSourceLines != null ? rowSourceLines : new Vector();
            this.colCount = Math.max(1, colCount);
            this.onNotesChangedCallback = callback;
        }

        public TableField(Vector headers, Vector rows, int colCount) {
            this(null, buildAllRows(headers, rows), buildHeaderFlags(headers, rows), null, colCount, null);
        }

        private static Vector buildAllRows(Vector headers, Vector rows) {
            Vector all = new Vector();
            if (headers != null && headers.size() > 0) {
                all.addElement(headers);
            }
            if (rows != null) {
                for (int i = 0; i < rows.size(); i++) {
                    all.addElement(rows.elementAt(i));
                }
            }
            return all;
        }

        private static Vector buildHeaderFlags(Vector headers, Vector rows) {
            Vector flags = new Vector();
            if (headers != null && headers.size() > 0) {
                flags.addElement(Boolean.TRUE);
            }
            if (rows != null) {
                for (int i = 0; i < rows.size(); i++) {
                    flags.addElement(Boolean.FALSE);
                }
            }
            return flags;
        }

        public static boolean isCellCheckbox(String text) {
            if (text == null) return false;
            String s = text.trim();
            return s.startsWith("[ ]") || StringUtils.startsWithIgnoreCase(s, "[x]")
                    || s.startsWith("[-]") || s.startsWith("[~]");
        }

        public static boolean isCellCheckboxChecked(String text) {
            if (text == null) return false;
            String s = text.trim();
            return StringUtils.startsWithIgnoreCase(s, "[x]") || isCellCheckboxCancelled(text);
        }

        public static boolean isCellCheckboxCancelled(String text) {
            if (text == null) return false;
            String s = text.trim();
            return s.startsWith("[-]") || s.startsWith("[~]");
        }

        public static String getCellCheckboxLabel(String text) {
            if (text == null) return "";
            String s = text.trim();
            if (s.startsWith("[ ]") || StringUtils.startsWithIgnoreCase(s, "[x]")
                    || s.startsWith("[-]") || s.startsWith("[~]")) {
                int close = s.indexOf(']');
                return close >= 0 ? s.substring(close + 1).trim() : "";
            }
            return s;
        }

        /**
         * Renders an authentic BlackBerry OS 5.0 system-style checkbox.
         */
        public static void drawSystemCheckbox(Graphics g, int boxX, int boxY, int boxSize,
                boolean checked, boolean cancelled, boolean focused, boolean dark) {
            if (boxSize < 13) {
                boxSize = 13;
            }

            int outerBorder = dark ? 0x64748B : 0x71717A;
            int innerShadow = dark ? 0x334155 : 0xD1D5DB;
            int bgFill = dark ? 0x0F172A : 0xFFFFFF;

            // Fill background with rounded corners
            g.setColor(bgFill);
            g.fillRoundRect(boxX, boxY, boxSize, boxSize, 4, 4);

            // Outer rounded border
            g.setColor(outerBorder);
            g.drawRoundRect(boxX, boxY, boxSize, boxSize, 4, 4);

            // Inner subtle 3D bevel (top and left inset shadow)
            g.setColor(innerShadow);
            g.drawLine(boxX + 1, boxY + 1, boxX + boxSize - 2, boxY + 1);
            g.drawLine(boxX + 1, boxY + 1, boxX + 1, boxY + boxSize - 2);

            // If cell is focused, draw clean focus outline
            if (focused) {
                int focusColor = dark ? 0x93C5FD : 0x2563EB;
                g.setColor(focusColor);
                g.drawRoundRect(boxX - 1, boxY - 1, boxSize + 2, boxSize + 2, 6, 6);
            }

            if (cancelled) {
                int dashColor = dark ? 0x94A3B8 : 0x475569;
                g.setColor(dashColor);
                int midY = boxY + boxSize / 2;
                g.drawLine(boxX + 3, midY - 1, boxX + boxSize - 4, midY - 1);
                g.drawLine(boxX + 3, midY, boxX + boxSize - 4, midY);
                g.drawLine(boxX + 3, midY + 1, boxX + boxSize - 4, midY + 1);
            } else if (checked) {
                // BlackBerry OS 5.0 native dark/black checkmark (white in dark mode)
                int ckColor = dark ? 0xF8FAFC : 0x111827;
                g.setColor(ckColor);

                int startX = boxX + 3;
                int startY = boxY + (boxSize * 48 / 100);
                int midX = boxX + (boxSize * 38 / 100);
                int midY = boxY + boxSize - 4;
                int endX = boxX + boxSize - 3;
                int endY = boxY + 3;

                // Thick, solid checkmark with crisp stems
                g.drawLine(startX, startY, midX, midY);
                g.drawLine(startX, startY + 1, midX, midY + 1);
                g.drawLine(startX, startY - 1, midX, midY - 1);

                g.drawLine(midX, midY, endX, endY);
                g.drawLine(midX, midY + 1, endX, endY + 1);
                g.drawLine(midX + 1, midY, endX + 1, endY);
                g.drawLine(midX, midY - 1, endX, endY - 1);
                g.drawLine(midX - 1, midY, endX - 1, endY);
            }
        }

        public boolean isRowHeader(int r) {
            if (isHeaderFlags != null && r >= 0 && r < isHeaderFlags.size()) {
                return ((Boolean) isHeaderFlags.elementAt(r)).booleanValue();
            }
            return (r == 0);
        }

        public int getFocusedSourceLine() {
            if (rowSourceLines != null && focusedRow >= 0 && focusedRow < rowSourceLines.size()) {
                return ((Integer) rowSourceLines.elementAt(focusedRow)).intValue();
            }
            return srcLine >= 0 ? srcLine : 0;
        }

        public int getFocusedColCharOffset() {
            if (page == null || rowSourceLines == null || focusedRow < 0 || focusedRow >= rowSourceLines.size()) {
                return 0;
            }
            int noteLineIdx = ((Integer) rowSourceLines.elementAt(focusedRow)).intValue();
            Vector lines = StringUtils.splitLines(page.getNotes());
            if (noteLineIdx < 0 || noteLineIdx >= lines.size()) {
                return 0;
            }
            String line = (String) lines.elementAt(noteLineIdx);
            int barCount = 0;
            for (int i = 0; i < line.length(); i++) {
                if (line.charAt(i) == '|') {
                    if (barCount == focusedCol) {
                        int next = i + 1;
                        while (next < line.length() && line.charAt(next) == ' ') {
                            next++;
                        }
                        return next;
                    }
                    barCount++;
                }
            }
            return 0;
        }

        public boolean setFocusedRowBySourceLine(int targetLine) {
            if (rowSourceLines == null || rowSourceLines.size() == 0) {
                return false;
            }
            int first = ((Integer) rowSourceLines.elementAt(0)).intValue();
            int last = ((Integer) rowSourceLines.elementAt(rowSourceLines.size() - 1)).intValue();
            if (targetLine < first || targetLine > last) {
                return false;
            }
            int bestRow = 0;
            for (int r = 0; r < rowSourceLines.size(); r++) {
                int rLine = ((Integer) rowSourceLines.elementAt(r)).intValue();
                if (rLine == targetLine) {
                    bestRow = r;
                    break;
                }
                if (rLine < targetLine) {
                    bestRow = r;
                }
            }
            focusedRow = bestRow;
            net.rim.device.api.ui.Screen scr = getScreen();
            if (scr != null) {
                if (rowY != null && focusedRow < rowY.length && rowHeights != null && focusedRow < rowHeights.length) {
                    scr.ensureRegionVisible(this, 0, rowY[focusedRow], getWidth(), rowHeights[focusedRow]);
                }
                invalidate();
            }
            return true;
        }

        public void setFocusedColByCharOffset(int charOffset) {
            if (page == null || rowSourceLines == null || focusedRow < 0 || focusedRow >= rowSourceLines.size()) {
                return;
            }
            int noteLineIdx = ((Integer) rowSourceLines.elementAt(focusedRow)).intValue();
            Vector lines = StringUtils.splitLines(page.getNotes());
            if (noteLineIdx < 0 || noteLineIdx >= lines.size()) {
                return;
            }
            String line = (String) lines.elementAt(noteLineIdx);
            int barCount = -1;
            for (int i = 0; i <= charOffset && i < line.length(); i++) {
                if (line.charAt(i) == '|') {
                    barCount++;
                }
            }
            if (barCount >= colCount) {
                barCount = colCount - 1;
            }
            if (barCount >= 0 && barCount < colCount) {
                focusedCol = barCount;
                net.rim.device.api.ui.Screen scr = getScreen();
                if (scr != null) {
                    if (rowY != null && focusedRow < rowY.length && rowHeights != null && focusedRow < rowHeights.length) {
                        scr.ensureRegionVisible(this, 0, rowY[focusedRow], getWidth(), rowHeights[focusedRow]);
                    }
                    invalidate();
                }
            }
        }

        public boolean handleTableClick() {
            if (focusedRow < 0 || focusedRow >= rows.size()) {
                return false;
            }
            Vector rowCells = (Vector) rows.elementAt(focusedRow);
            // 1. If focused column has a checkbox, toggle it
            if (focusedCol >= 0 && focusedCol < rowCells.size()) {
                String cell = (String) rowCells.elementAt(focusedCol);
                if (isCellCheckbox(cell)) {
                    toggleCheckbox(focusedRow, focusedCol);
                    return true;
                }
            }
            // 2. If row has any checkbox, toggle the first one found
            for (int c = 0; c < rowCells.size(); c++) {
                String cell = (String) rowCells.elementAt(c);
                if (isCellCheckbox(cell)) {
                    focusedCol = c;
                    toggleCheckbox(focusedRow, c);
                    return true;
                }
            }
            return false;
        }

        protected boolean navigationClick(int status, int time) {
            if (handleTableClick()) {
                return true;
            }
            return super.navigationClick(status, time);
        }

        public void toggleCheckbox(int r, int c) {
            if (r < 0 || r >= rows.size()) return;
            Vector rowCells = (Vector) rows.elementAt(r);
            if (c < 0 || c >= rowCells.size()) return;

            String oldCell = (String) rowCells.elementAt(c);
            if (!isCellCheckbox(oldCell)) return;

            boolean nowChecked = !isCellCheckboxChecked(oldCell);
            String label = getCellCheckboxLabel(oldCell);
            String newCell = (nowChecked ? "[x]" : "[ ]") + (label.length() > 0 ? " " + label : "");
            rowCells.setElementAt(newCell, c);

            if (page != null && rowSourceLines != null && r < rowSourceLines.size()) {
                int noteLineIdx = ((Integer) rowSourceLines.elementAt(r)).intValue();
                updateCheckboxInPageNotes(noteLineIdx, c, nowChecked);
            }

            invalidate();
            if (onNotesChangedCallback != null) {
                onNotesChangedCallback.run();
            }
        }

        private void updateCheckboxInPageNotes(int noteLineIdx, int colIdx, boolean checked) {
            if (page == null) return;
            String notes = page.getNotes();
            if (notes == null) return;
            Vector lines = StringUtils.splitLines(notes);
            if (noteLineIdx < 0 || noteLineIdx >= lines.size()) return;

            String oldLine = (String) lines.elementAt(noteLineIdx);
            Vector cells = parseTableRow(oldLine);
            if (colIdx >= 0 && colIdx < cells.size()) {
                String cell = (String) cells.elementAt(colIdx);
                String label = getCellCheckboxLabel(cell);
                String updatedCell = (checked ? "[x]" : "[ ]") + (label.length() > 0 ? " " + label : "");
                cells.setElementAt(updatedCell, colIdx);

                StringBuffer sb = new StringBuffer("|");
                for (int i = 0; i < cells.size(); i++) {
                    sb.append(" ").append(cells.elementAt(i)).append(" |");
                }
                lines.setElementAt(sb.toString(), noteLineIdx);

                StringBuffer newNotes = new StringBuffer();
                for (int j = 0; j < lines.size(); j++) {
                    newNotes.append((String) lines.elementAt(j));
                    if (j < lines.size() - 1) {
                        newNotes.append("\n");
                    }
                }
                page.setNotes(newNotes.toString());
                page.setModifiedTime(System.currentTimeMillis());
                NotebookStoreManager.getInstance().commitAsync();
            }
        }

        protected void onFocus(int direction) {
            super.onFocus(direction);
            int numRows = rows.size();
            if (numRows > 0) {
                if (direction > 0) {
                    focusedRow = 0;
                } else if (direction < 0) {
                    focusedRow = numRows - 1;
                }
            } else {
                focusedRow = 0;
            }
            invalidate();
        }

        protected void onUnfocus() {
            super.onUnfocus();
            invalidate();
        }

        protected boolean navigationMovement(int dx, int dy, int status, int time) {
            int numRows = rows.size();
            if (dy > 0) {
                if (focusedRow < numRows - 1) {
                    focusedRow++;
                    invalidate();
                    net.rim.device.api.ui.Screen scr = getScreen();
                    if (scr != null && rowY != null && focusedRow < rowY.length && rowHeights != null && focusedRow < rowHeights.length) {
                        scr.ensureRegionVisible(this, 0, rowY[focusedRow], getWidth(), rowHeights[focusedRow]);
                    }
                    return true;
                }
            } else if (dy < 0) {
                if (focusedRow > 0) {
                    focusedRow--;
                    invalidate();
                    net.rim.device.api.ui.Screen scr = getScreen();
                    if (scr != null && rowY != null && focusedRow < rowY.length && rowHeights != null && focusedRow < rowHeights.length) {
                        scr.ensureRegionVisible(this, 0, rowY[focusedRow], getWidth(), rowHeights[focusedRow]);
                    }
                    return true;
                }
            } else if (dx > 0) {
                if (focusedCol < colCount - 1) {
                    focusedCol++;
                    invalidate();
                    return true;
                }
            } else if (dx < 0) {
                if (focusedCol > 0) {
                    focusedCol--;
                    invalidate();
                    return true;
                }
            }
            return super.navigationMovement(dx, dy, status, time);
        }

        public void getFocusRect(XYRect rect) {
            if (rowY != null && focusedRow >= 0 && focusedRow < rowY.length && rowHeights != null && focusedRow < rowHeights.length) {
                rect.set(0, rowY[focusedRow], getWidth(), rowHeights[focusedRow]);
            } else {
                rect.set(0, 0, getWidth(), 20);
            }
        }

        protected void drawFocus(Graphics g, boolean on) {
            if (on && rowY != null && focusedRow >= 0 && focusedRow < rowY.length) {
                boolean dark = AppSettings.getInstance().isDarkMode();
                int y = rowY[focusedRow] + 4;
                int x = 7;
                if (colWidths != null && focusedCol >= 0 && focusedCol < colWidths.length) {
                    int cellX = 5;
                    for (int c = 0; c < focusedCol; c++) {
                        cellX += colWidths[c];
                    }
                    x = cellX + 2;
                }
                Vector rowCells = (Vector) rows.elementAt(focusedRow);
                String cell = (focusedCol >= 0 && focusedCol < rowCells.size()) ? (String) rowCells.elementAt(focusedCol) : "";
                if (!isCellCheckbox(cell)) {
                    g.setColor(dark ? 0x9999AA : 0x888888);
                    g.fillRect(x, y, 2, baseFont.getHeight());
                }
            }
        }

        public int getPreferredWidth() {
            return Graphics.getScreenWidth();
        }

        public int getPreferredHeight() {
            return totalHeight;
        }

        protected void layout(int width, int height) {
            int numRows = rows.size();
            rowHeights = new int[numRows];
            rowY = new int[numRows];
            wrappedCells = new Vector[numRows][colCount];

            int tableWidth = width - 10;
            colWidths = new int[colCount];

            int[] colWeights = new int[colCount];
            int totalWeight = 0;
            for (int c = 0; c < colCount; c++) {
                int maxLen = 3;
                boolean onlyCheckboxes = true;
                for (int r = 0; r < numRows; r++) {
                    Vector rowCells = (Vector) rows.elementAt(r);
                    if (c < rowCells.size()) {
                        String cell = (String) rowCells.elementAt(c);
                        if (!isCellCheckbox(cell)) {
                            onlyCheckboxes = false;
                        }
                        if (cell.length() > maxLen) {
                            maxLen = cell.length();
                        }
                    }
                }
                if (onlyCheckboxes) {
                    colWeights[c] = 4;
                } else {
                    colWeights[c] = Math.min(30, Math.max(6, maxLen));
                }
                totalWeight += colWeights[c];
            }
            if (totalWeight <= 0) totalWeight = colCount;

            int allocatedWidth = 0;
            for (int c = 0; c < colCount; c++) {
                if (c == colCount - 1) {
                    colWidths[c] = Math.max(24, tableWidth - allocatedWidth);
                } else {
                    int w = (tableWidth * colWeights[c]) / totalWeight;
                    if (w < 26) w = 26;
                    colWidths[c] = w;
                    allocatedWidth += w;
                }
            }

            int curY = 2;
            for (int r = 0; r < numRows; r++) {
                Vector rowCells = (Vector) rows.elementAt(r);
                boolean isHdr = isRowHeader(r);
                Font font = isHdr ? boldFont : baseFont;
                int fontH = font.getHeight();
                int maxLinesInRow = 1;

                rowY[r] = curY;

                for (int c = 0; c < colCount; c++) {
                    String cellText = c < rowCells.size() ? (String) rowCells.elementAt(c) : "";
                    boolean hasCb = isCellCheckbox(cellText);
                    int availW = colWidths[c] - 8;
                    if (hasCb) {
                        availW -= (Math.max(14, fontH - 2) + 6);
                    }
                    if (availW < 10) availW = 10;

                    String textToWrap = hasCb ? getCellCheckboxLabel(cellText) : cellText;
                    Vector lines = wrapText(textToWrap, font, availW);
                    wrappedCells[r][c] = lines;
                    if (lines.size() > maxLinesInRow) {
                        maxLinesInRow = lines.size();
                    }
                }

                rowHeights[r] = maxLinesInRow * fontH + 8;
                curY += rowHeights[r];
            }

            totalHeight = curY + 2;
            setExtent(width, totalHeight);
        }

        protected void paint(Graphics g) {
            boolean dark = AppSettings.getInstance().isDarkMode();
            int xOffset = 5;
            int totalTableWidth = 0;
            for (int c = 0; c < colCount; c++) {
                totalTableWidth += colWidths[c];
            }

            int headerBg = dark ? 0x1E293B : 0xEAEEF3;
            int headerTextColor = dark ? 0xF8FAFC : 0x1F2937;
            int borderColor = dark ? 0x334155 : 0xD0D7DE;
            int rowBgEven = dark ? 0x000000 : 0xFFFFFF;
            int rowBgOdd = dark ? 0x0F172A : 0xF8FAFC;
            int dataTextColor = dark ? 0xF1F5F9 : 0x222222;

            XYRect clip = g.getClippingRect();
            int clipY = clip != null ? clip.y : 0;
            int clipBottom = clip != null ? (clip.y + clip.height) : 32000;
            int numRows = rows.size();
            for (int r = 0; r < numRows; r++) {
                int y = rowY[r];
                int h = rowHeights[r];
                if (y + h < clipY) {
                    continue;
                }
                if (y > clipBottom) {
                    break;
                }
                boolean isHdr = isRowHeader(r);

                int bg = isHdr ? headerBg : (r % 2 == 0 ? rowBgEven : rowBgOdd);
                g.setColor(bg);
                g.fillRect(xOffset, y, totalTableWidth, h);

                Font font = isHdr ? boldFont : baseFont;
                int fontH = font.getHeight();
                g.setFont(font);

                int cellX = xOffset;
                for (int c = 0; c < colCount; c++) {
                    int cw = colWidths[c];

                    Vector cellLines = (wrappedCells != null && r < wrappedCells.length && c < wrappedCells[r].length)
                            ? wrappedCells[r][c] : null;
                    Vector rawCells = (Vector) rows.elementAt(r);
                    String rawCell = c < rawCells.size() ? (String) rawCells.elementAt(c) : "";
                    boolean hasCb = isCellCheckbox(rawCell);
                    boolean isChecked = isCellCheckboxChecked(rawCell);

                    int textX = cellX + 4;
                    if (hasCb) {
                        int boxSize = Math.max(14, fontH - 2);
                        int boxY = y + 4 + (fontH - boxSize) / 2;
                        int boxX = cellX + 4;
                        boolean isCancelled = isCellCheckboxCancelled(rawCell);
                        boolean isCellFocused = isFocus() && (r == focusedRow) && (c == focusedCol);

                        drawSystemCheckbox(g, boxX, boxY, boxSize, isChecked, isCancelled, isCellFocused, dark);
                        textX += boxSize + 6;
                    }

                    if (cellLines != null) {
                        int defaultCellColor = isHdr ? headerTextColor : dataTextColor;
                        int codeTextColor = dark ? 0xFB7185 : 0x990000;
                        int highlightTextColor = dark ? 0xFEF08A : 0x000000;
                        int linkTextColor = dark ? 0x60A5FA : 0x1D4ED8;
                        int strikeColor = dark ? 0x94A3B8 : 0x777777;
                        for (int l = 0; l < cellLines.size(); l++) {
                            String lineStr = (String) cellLines.elementAt(l);
                            int lineY = y + 4 + l * fontH;
                            if (hasInlineMarkup(lineStr)) {
                                Vector segs = parseInlineSpans(lineStr);
                                int sx = textX;
                                for (int si = 0; si < segs.size(); si++) {
                                    SpanSegment seg = (SpanSegment) segs.elementAt(si);
                                    Font sf = isHdr ? deriveBoldFont(seg) : getFontForSegment(seg);
                                    int sw = sf.getAdvance(seg.text);
                                    if (seg.isHighlight) {
                                        g.setColor(dark ? 0x785B00 : 0xFFF3A8);
                                        g.fillRect(sx, lineY - 1, sw, sf.getHeight() + 2);
                                    } else if (seg.isCode) {
                                        g.setColor(dark ? 0x27272A : 0xECEFF1);
                                        g.fillRect(sx, lineY - 1, sw, sf.getHeight() + 2);
                                    }
                                    if (seg.isLink) g.setColor(linkTextColor);
                                    else if (seg.isHighlight) g.setColor(highlightTextColor);
                                    else if (seg.isCode) g.setColor(codeTextColor);
                                    else g.setColor(defaultCellColor);
                                    g.setFont(sf);
                                    g.drawText(seg.text, sx, lineY);
                                    if (seg.isUnderline || seg.isLink) {
                                        g.setColor(seg.isLink ? linkTextColor : defaultCellColor);
                                        g.drawLine(sx, lineY + sf.getHeight() - 1, sx + sw, lineY + sf.getHeight() - 1);
                                    }
                                    if (seg.isStrike) {
                                        g.setColor(strikeColor);
                                        g.drawLine(sx, lineY + sf.getHeight() / 2, sx + sw, lineY + sf.getHeight() / 2);
                                    }
                                    sx += sw;
                                }
                            } else {
                                g.setFont(font);
                                g.setColor(defaultCellColor);
                                g.drawText(lineStr, textX, lineY);
                            }
                        }
                    }

                    g.setColor(borderColor);
                    g.drawLine(cellX, y, cellX, y + h);

                    cellX += cw;
                }

                g.setColor(borderColor);
                g.drawLine(cellX, y, cellX, y + h);

                g.drawLine(xOffset, y, xOffset + totalTableWidth, y);
                g.drawLine(xOffset, y + h, xOffset + totalTableWidth, y + h);
            }
        }
    }

    // ==========================================
    // Callout & Bullet Item Helpers
    // ==========================================
    private static String stripCalloutPrefix(String str) {
        if (str == null) return "";
        String s = str.trim();
        if (s.startsWith("* ") || s.startsWith("> ")) {
            return s.substring(2).trim();
        } else if (s.startsWith("*") || s.startsWith(">")) {
            return s.substring(1).trim();
        }
        return s;
    }

    private static boolean isAlertStart(String text) {
        if (text == null) return false;
        String s = text.trim();
        if (s.startsWith("* ") || s.startsWith("> ")) {
            s = s.substring(2).trim();
        } else if (s.startsWith("*") || s.startsWith(">")) {
            s = s.substring(1).trim();
        }
        String u = s.toUpperCase();
        return u.startsWith("[!NOTE]") || u.startsWith("[!TIP]") || u.startsWith("[!WARNING]")
                || u.startsWith("[!IMPORTANT]") || u.startsWith("[!CAUTION]");
    }

    private static boolean isCalloutItem(String trimmed) {
        if (trimmed == null || trimmed.length() == 0) {
            return false;
        }
        if (trimmed.equals("***")) {
            return false;
        }
        if (trimmed.startsWith("**")) {
            return false;
        }
        if (isTaskItem(trimmed)) {
            return false;
        }
        if (trimmed.startsWith("* ")) {
            return true;
        }
        if (trimmed.equals("*")) {
            return true;
        }
        if (trimmed.startsWith("*") && !trimmed.endsWith("*")) {
            return true;
        }
        return false;
    }

    private static boolean isBulletItem(String trimmed) {
        if (trimmed == null || trimmed.length() == 0) {
            return false;
        }
        if (trimmed.startsWith("•")) {
            return true;
        }
        if (trimmed.startsWith("- ") || trimmed.equals("-")) {
            return true;
        }
        if (trimmed.startsWith("+ ") || trimmed.equals("+")) {
            return true;
        }
        if (trimmed.startsWith(">")) {
            return true;
        }
        return false;
    }

    public static class BlockquoteField extends Field {
        public static final int ALERT_NONE = 0;
        public static final int ALERT_NOTE = 1;
        public static final int ALERT_TIP = 2;
        public static final int ALERT_WARNING = 3;
        public static final int ALERT_IMPORTANT = 4;
        public static final int ALERT_CAUTION = 5;

        private Vector lines;
        private Vector wrappedLines;
        private int cachedHeight;
        private int focusedLine = 0;
        public int cursorCol = 0;
        private int alertType = ALERT_NONE;
        private String alertTitle = null;
        /**
         * Source line index in the notes string this field was rendered from (-1 if
         * unknown).
         */
        public int srcLine = -1;

        public BlockquoteField(Vector lines) {
            super(Field.FOCUSABLE);
            this.lines = lines != null ? lines : new Vector();
            detectAlert();
        }

        private void detectAlert() {
            if (lines.size() == 0) return;
            String first = ((String) lines.elementAt(0)).trim();
            String upper = first.toUpperCase();
            int tagLen = 0;
            if (upper.startsWith("[!NOTE]")) {
                alertType = ALERT_NOTE;
                alertTitle = "NOTE";
                tagLen = 7;
            } else if (upper.startsWith("[!TIP]")) {
                alertType = ALERT_TIP;
                alertTitle = "TIP";
                tagLen = 6;
            } else if (upper.startsWith("[!WARNING]")) {
                alertType = ALERT_WARNING;
                alertTitle = "WARNING";
                tagLen = 10;
            } else if (upper.startsWith("[!IMPORTANT]")) {
                alertType = ALERT_IMPORTANT;
                alertTitle = "IMPORTANT";
                tagLen = 12;
            } else if (upper.startsWith("[!CAUTION]")) {
                alertType = ALERT_CAUTION;
                alertTitle = "CAUTION";
                tagLen = 10;
            }

            if (alertTitle != null) {
                String remainder = first.substring(tagLen).trim();
                if (remainder.length() > 0) {
                    lines.setElementAt(remainder, 0);
                } else {
                    if (lines.size() > 1) {
                        lines.removeElementAt(0);
                    } else {
                        lines.setElementAt("", 0);
                    }
                }
            }
        }

        public int getPreferredWidth() {
            return Graphics.getScreenWidth();
        }

        public int getPreferredHeight() {
            return cachedHeight;
        }

        protected void layout(int width, int height) {
            int textWidth = width - 10 - 18;
            if (textWidth < 50) textWidth = 50;
            wrappedLines = new Vector();
            for (int i = 0; i < lines.size(); i++) {
                String l = (String) lines.elementAt(i);
                Vector w = wrapText(l, italicFont, textWidth);
                for (int k = 0; k < w.size(); k++) {
                    wrappedLines.addElement(w.elementAt(k));
                }
            }
            if (wrappedLines.size() == 0) {
                wrappedLines.addElement("");
            }
            int fontH = italicFont.getHeight();
            int headerH = (alertTitle != null) ? (boldFont.getHeight() + 4) : 0;
            cachedHeight = headerH + wrappedLines.size() * (fontH + 4) + 12;
            setExtent(width, cachedHeight);
        }

        protected void onFocus(int direction) {
            super.onFocus(direction);
            int count = wrappedLines != null ? wrappedLines.size() : lines.size();
            if (count > 0) {
                if (direction > 0) {
                    focusedLine = 0;
                    cursorCol = 0;
                } else if (direction < 0) {
                    focusedLine = count - 1;
                    cursorCol = getLineLen(focusedLine);
                }
            }
            invalidate();
        }

        protected void onUnfocus() {
            super.onUnfocus();
            invalidate();
        }

        protected boolean navigationMovement(int dx, int dy, int status, int time) {
            int numLines = wrappedLines != null ? wrappedLines.size() : 1;
            int headerH = (alertTitle != null) ? (boldFont.getHeight() + 4) : 0;
            int lineH = italicFont.getHeight() + 4;
            if (dy > 0) {
                if (focusedLine < numLines - 1) {
                    focusedLine++;
                    int maxCol = getLineLen(focusedLine);
                    if (cursorCol > maxCol) cursorCol = maxCol;
                    invalidate();
                    ensureVisible(headerH, lineH);
                    return true;
                }
            } else if (dy < 0) {
                if (focusedLine > 0) {
                    focusedLine--;
                    int maxCol = getLineLen(focusedLine);
                    if (cursorCol > maxCol) cursorCol = maxCol;
                    invalidate();
                    ensureVisible(headerH, lineH);
                    return true;
                }
            }
            if (dx > 0) {
                int maxCol = getLineLen(focusedLine);
                if (cursorCol < maxCol) {
                    cursorCol = Math.min(cursorCol + dx, maxCol);
                    invalidate();
                    ensureVisible(headerH, lineH);
                    return true;
                } else if (focusedLine < numLines - 1) {
                    focusedLine++;
                    cursorCol = 0;
                    invalidate();
                    ensureVisible(headerH, lineH);
                    return true;
                }
            } else if (dx < 0) {
                if (cursorCol > 0) {
                    cursorCol = Math.max(cursorCol + dx, 0);
                    invalidate();
                    ensureVisible(headerH, lineH);
                    return true;
                } else if (focusedLine > 0) {
                    focusedLine--;
                    cursorCol = getLineLen(focusedLine);
                    invalidate();
                    ensureVisible(headerH, lineH);
                    return true;
                }
            }
            return super.navigationMovement(dx, dy, status, time);
        }

        private int getLineLen(int l) {
            if (wrappedLines != null && l >= 0 && l < wrappedLines.size()) {
                String s = (String) wrappedLines.elementAt(l);
                return s != null ? s.length() : 0;
            }
            return 0;
        }

        private void ensureVisible(int headerH, int lineH) {
            net.rim.device.api.ui.Screen scr = getScreen();
            if (scr != null) {
                int y = 6 + headerH + focusedLine * lineH;
                int cx = 11;
                if (wrappedLines != null && focusedLine >= 0 && focusedLine < wrappedLines.size()) {
                    String l = (String) wrappedLines.elementAt(focusedLine);
                    if (cursorCol > 0 && l != null) {
                        int col = Math.min(cursorCol, l.length());
                        cx = 11 + italicFont.getAdvance(l.substring(0, col));
                    }
                }
                scr.ensureRegionVisible(this, cx, y, 4, lineH);
            }
        }

        public void getFocusRect(XYRect rect) {
            int headerH = (alertTitle != null) ? (boldFont.getHeight() + 4) : 0;
            int lineH = italicFont.getHeight() + 4;
            rect.set(0, 6 + headerH + focusedLine * lineH, getWidth(), lineH);
        }

        protected void drawFocus(Graphics g, boolean on) {
            if (on) {
                int headerH = (alertTitle != null) ? (boldFont.getHeight() + 4) : 0;
                int lineH = italicFont.getHeight() + 4;
                int y = 6 + headerH + focusedLine * lineH;
                int cx = 16;
                int charW = 0;
                boolean onChar = false;
                String chStr = null;
                if (wrappedLines != null && focusedLine >= 0 && focusedLine < wrappedLines.size()) {
                    String l = (String) wrappedLines.elementAt(focusedLine);
                    if (l != null) {
                        int len = l.length();
                        int col = Math.max(0, Math.min(cursorCol, len));
                        if (col > 0) {
                            cx = 16 + italicFont.getAdvance(l.substring(0, col));
                        }
                        if (col < len) {
                            onChar = true;
                            chStr = l.substring(col, col + 1);
                            charW = italicFont.getAdvance(chStr);
                        }
                    }
                }
                drawCaret(g, cx, y, charW, italicFont.getHeight(), onChar, chStr, italicFont);
            }
        }

        public int getFocusedSourceLine() {
            if (lines == null || lines.size() == 0) {
                return srcLine >= 0 ? srcLine : 0;
            }
            int count = 0;
            for (int i = 0; i < lines.size(); i++) {
                String l = (String) lines.elementAt(i);
                Vector w = wrapText(l, italicFont, getWidth() - 28);
                int numWrap = (w != null && w.size() > 0) ? w.size() : 1;
                if (focusedLine < count + numWrap) {
                    return (srcLine >= 0 ? srcLine : 0) + i;
                }
                count += numWrap;
            }
            return srcLine >= 0 ? srcLine : 0;
        }

        public boolean setFocusedLineBySourceLine(int targetLine) {
            if (srcLine < 0 || lines == null || lines.size() == 0) {
                return false;
            }
            if (targetLine < srcLine || targetLine >= srcLine + lines.size()) {
                return false;
            }
            int rel = targetLine - srcLine;
            int count = 0;
            int wrapW = getWidth() > 28 ? (getWidth() - 28) : (Graphics.getScreenWidth() - 28);
            for (int i = 0; i < rel; i++) {
                String l = (String) lines.elementAt(i);
                Vector w = wrapText(l, italicFont, wrapW);
                count += (w != null && w.size() > 0) ? w.size() : 1;
            }
            int maxLines = wrappedLines != null ? wrappedLines.size() : 1;
            focusedLine = Math.max(0, Math.min(count, maxLines - 1));
            if (getScreen() != null) {
                int headerH = (alertTitle != null) ? (boldFont.getHeight() + 4) : 0;
                int lineH = italicFont.getHeight() + 4;
                ensureVisible(headerH, lineH);
                invalidate();
            }
            return true;
        }

        public int getCursorCharOffset() {
            int lineLen = getLineLen(focusedLine);
            int col = Math.min(cursorCol, lineLen);
            return 2 + col;
        }

        public void setCursorCharOffset(int offset) {
            int col = offset - 2;
            if (col < 0) col = 0;
            int len = getLineLen(focusedLine);
            cursorCol = Math.min(col, len);
            if (getScreen() != null) {
                invalidate();
            }
        }

        protected void paint(Graphics g) {
            boolean dark = AppSettings.getInstance().isDarkMode();
            int w = getWidth() - 10;
            int bg, bar, textColor;

            switch (alertType) {
                case ALERT_NOTE:
                    bg = dark ? 0x0F172A : 0xEFF6FF;
                    bar = dark ? 0x60A5FA : 0x2563EB;
                    textColor = dark ? 0xDBEAFE : 0x1E3A8A;
                    break;
                case ALERT_TIP:
                    bg = dark ? 0x052E16 : 0xF0FDF4;
                    bar = dark ? 0x4ADE80 : 0x16A34A;
                    textColor = dark ? 0xDCFCE7 : 0x14532D;
                    break;
                case ALERT_WARNING:
                    bg = dark ? 0x281B04 : 0xFFFBEB;
                    bar = dark ? 0xFBBF24 : 0xD97706;
                    textColor = dark ? 0xFEF3C7 : 0x78350F;
                    break;
                case ALERT_IMPORTANT:
                case ALERT_CAUTION:
                    bg = dark ? 0x2D0606 : 0xFEF2F2;
                    bar = dark ? 0xF87171 : 0xDC2626;
                    textColor = dark ? 0xFEE2E2 : 0x7F1D1D;
                    break;
                default:
                    bg = dark ? 0x180D26 : 0xFAF8FC;
                    bar = dark ? 0xC084FC : 0x7719AA;
                    textColor = dark ? 0xF3E8FF : 0x4A5568;
                    break;
            }

            g.setColor(bg);
            g.fillRect(5, 2, w, cachedHeight - 4);
            g.setColor(bar);
            g.fillRect(5, 2, 4, cachedHeight - 4);

            int y = 6;
            if (alertTitle != null) {
                g.setFont(boldFont);
                g.setColor(bar);
                g.drawText(alertTitle, 16, y);
                y += boldFont.getHeight() + 4;
            }

            g.setFont(italicFont);
            g.setColor(textColor);
            int fontH = italicFont.getHeight();
            int lineH = fontH + 4;
            XYRect clip = g.getClippingRect();
            int clipY = clip != null ? clip.y : 0;
            int clipBottom = clip != null ? (clip.y + clip.height) : 32000;
            if (wrappedLines != null) {
                for (int i = 0; i < wrappedLines.size(); i++) {
                    if (y + lineH < clipY) {
                        y += lineH;
                        continue;
                    }
                    if (y > clipBottom) {
                        break;
                    }
                    String l = (String) wrappedLines.elementAt(i);
                    g.drawText(l, 16, y);
                    y += lineH;
                }
            }
        }
    }

    // ==========================================
    // Code Block Rendering
    // ==========================================
    public static class CodeBlockField extends Field {
        private Vector codeLines;
        private Vector wrappedLines;
        private int cachedHeight;
        private int focusedLine = 0;
        public int cursorCol = 0;
        /**
         * Source line index in the notes string this field was rendered from (-1 if
         * unknown).
         */
        public int srcLine = -1;

        public CodeBlockField(Vector codeLines) {
            super(Field.FOCUSABLE);
            this.codeLines = codeLines != null ? codeLines : new Vector();
        }

        public int getPreferredWidth() {
            return Graphics.getScreenWidth();
        }

        public int getPreferredHeight() {
            return cachedHeight;
        }

        protected void layout(int width, int height) {
            int textWidth = width - 10 - 14;
            wrappedLines = new Vector();
            for (int i = 0; i < codeLines.size(); i++) {
                String l = (String) codeLines.elementAt(i);
                Vector w = wrapText(l, monoFont, textWidth);
                for (int k = 0; k < w.size(); k++) {
                    wrappedLines.addElement(w.elementAt(k));
                }
            }
            if (wrappedLines.size() == 0) {
                wrappedLines.addElement("");
            }
            int fontH = monoFont.getHeight();
            cachedHeight = wrappedLines.size() * (fontH + 3) + 12;
            setExtent(width, cachedHeight);
        }

        protected void onFocus(int direction) {
            super.onFocus(direction);
            int count = wrappedLines != null ? wrappedLines.size() : codeLines.size();
            if (count > 0) {
                if (direction > 0) {
                    focusedLine = 0;
                    cursorCol = 0;
                } else if (direction < 0) {
                    focusedLine = count - 1;
                    cursorCol = getLineLen(focusedLine);
                }
            }
            invalidate();
        }

        protected void onUnfocus() {
            super.onUnfocus();
            invalidate();
        }

        protected boolean navigationMovement(int dx, int dy, int status, int time) {
            int numLines = wrappedLines != null ? wrappedLines.size() : 1;
            int lineH = monoFont.getHeight() + 3;
            if (dy > 0) {
                if (focusedLine < numLines - 1) {
                    focusedLine++;
                    int maxCol = getLineLen(focusedLine);
                    if (cursorCol > maxCol) cursorCol = maxCol;
                    invalidate();
                    ensureVisible(lineH);
                    return true;
                }
            } else if (dy < 0) {
                if (focusedLine > 0) {
                    focusedLine--;
                    int maxCol = getLineLen(focusedLine);
                    if (cursorCol > maxCol) cursorCol = maxCol;
                    invalidate();
                    ensureVisible(lineH);
                    return true;
                }
            }
            if (dx > 0) {
                int maxCol = getLineLen(focusedLine);
                if (cursorCol < maxCol) {
                    cursorCol = Math.min(cursorCol + dx, maxCol);
                    invalidate();
                    ensureVisible(lineH);
                    return true;
                } else if (focusedLine < numLines - 1) {
                    focusedLine++;
                    cursorCol = 0;
                    invalidate();
                    ensureVisible(lineH);
                    return true;
                }
            } else if (dx < 0) {
                if (cursorCol > 0) {
                    cursorCol = Math.max(cursorCol + dx, 0);
                    invalidate();
                    ensureVisible(lineH);
                    return true;
                } else if (focusedLine > 0) {
                    focusedLine--;
                    cursorCol = getLineLen(focusedLine);
                    invalidate();
                    ensureVisible(lineH);
                    return true;
                }
            }
            return super.navigationMovement(dx, dy, status, time);
        }

        private int getLineLen(int l) {
            if (wrappedLines != null && l >= 0 && l < wrappedLines.size()) {
                String s = (String) wrappedLines.elementAt(l);
                return s != null ? s.length() : 0;
            }
            return 0;
        }

        private void ensureVisible(int lineH) {
            net.rim.device.api.ui.Screen scr = getScreen();
            if (scr != null) {
                int y = 6 + focusedLine * lineH;
                int cx = 8;
                if (wrappedLines != null && focusedLine >= 0 && focusedLine < wrappedLines.size()) {
                    String l = (String) wrappedLines.elementAt(focusedLine);
                    if (cursorCol > 0 && l != null) {
                        int col = Math.min(cursorCol, l.length());
                        cx = 8 + monoFont.getAdvance(l.substring(0, col));
                    }
                }
                scr.ensureRegionVisible(this, cx, y, 4, lineH);
            }
        }

        public void getFocusRect(XYRect rect) {
            int lineH = monoFont.getHeight() + 3;
            rect.set(0, 6 + focusedLine * lineH, getWidth(), lineH);
        }

        protected void drawFocus(Graphics g, boolean on) {
            if (on) {
                int lineH = monoFont.getHeight() + 3;
                int y = 6 + focusedLine * lineH;
                int cx = 12;
                int charW = 0;
                boolean onChar = false;
                String chStr = null;
                if (wrappedLines != null && focusedLine >= 0 && focusedLine < wrappedLines.size()) {
                    String l = (String) wrappedLines.elementAt(focusedLine);
                    if (l != null) {
                        int len = l.length();
                        int col = Math.max(0, Math.min(cursorCol, len));
                        if (col > 0) {
                            cx = 12 + monoFont.getAdvance(l.substring(0, col));
                        }
                        if (col < len) {
                            onChar = true;
                            chStr = l.substring(col, col + 1);
                            charW = monoFont.getAdvance(chStr);
                        }
                    }
                }
                drawCaret(g, cx, y, charW, monoFont.getHeight(), onChar, chStr, monoFont);
            }
        }

        public int getFocusedSourceLine() {
            if (codeLines == null || codeLines.size() == 0) {
                return (srcLine >= 0 ? srcLine + 1 : 0);
            }
            int count = 0;
            for (int i = 0; i < codeLines.size(); i++) {
                String l = (String) codeLines.elementAt(i);
                Vector w = wrapText(l, monoFont, getWidth() - 24);
                int numWrap = (w != null && w.size() > 0) ? w.size() : 1;
                if (focusedLine < count + numWrap) {
                    return (srcLine >= 0 ? srcLine + 1 : 0) + i;
                }
                count += numWrap;
            }
            return (srcLine >= 0 ? srcLine + 1 : 0);
        }

        public boolean setFocusedLineBySourceLine(int targetLine) {
            if (srcLine < 0 || codeLines == null) {
                return false;
            }
            if (targetLine < srcLine || targetLine > srcLine + codeLines.size()) {
                return false;
            }
            int rel = targetLine - (srcLine + 1);
            if (rel < 0) {
                focusedLine = 0;
            } else {
                int count = 0;
                int wrapW = getWidth() > 24 ? (getWidth() - 24) : (Graphics.getScreenWidth() - 24);
                for (int i = 0; i < rel && i < codeLines.size(); i++) {
                    String l = (String) codeLines.elementAt(i);
                    Vector w = wrapText(l, monoFont, wrapW);
                    count += (w != null && w.size() > 0) ? w.size() : 1;
                }
                int maxLines = wrappedLines != null ? wrappedLines.size() : 1;
                focusedLine = Math.max(0, Math.min(count, maxLines - 1));
            }
            if (getScreen() != null) {
                int lineH = monoFont.getHeight() + 3;
                ensureVisible(lineH);
                invalidate();
            }
            return true;
        }

        public int getCursorCharOffset() {
            int lineLen = getLineLen(focusedLine);
            return Math.min(cursorCol, lineLen);
        }

        public void setCursorCharOffset(int offset) {
            int len = getLineLen(focusedLine);
            cursorCol = Math.min(offset, len);
            if (getScreen() != null) {
                invalidate();
            }
        }

        protected void paint(Graphics g) {
            boolean dark = AppSettings.getInstance().isDarkMode();
            int w = getWidth() - 10;
            int bg = dark ? 0x0F172A : 0xF4F6F8;
            int border = dark ? 0x334155 : 0xD1D5DB;
            int textColor = dark ? 0x38BDF8 : 0x1F2937;

            g.setColor(bg);
            g.fillRect(5, 2, w, cachedHeight - 4);
            g.setColor(border);
            g.drawRect(5, 2, w, cachedHeight - 4);

            g.setFont(monoFont);
            g.setColor(textColor);
            int y = 6;
            int fontH = monoFont.getHeight();
            int lineH = fontH + 3;
            XYRect clip = g.getClippingRect();
            int clipY = clip != null ? clip.y : 0;
            int clipBottom = clip != null ? (clip.y + clip.height) : 32000;
            if (wrappedLines != null) {
                for (int i = 0; i < wrappedLines.size(); i++) {
                    if (y + lineH < clipY) {
                        y += lineH;
                        continue;
                    }
                    if (y > clipBottom) {
                        break;
                    }
                    String l = (String) wrappedLines.elementAt(i);
                    g.drawText(l, 12, y);
                    y += lineH;
                }
            }
        }
    }

    // ==========================================
    // Checklist / Task Item Rendering
    // ==========================================
    private static boolean isTaskItem(String line) {
        if (line == null) {
            return false;
        }
        String s = line.trim();
        if (s.startsWith("- ") || s.startsWith("* ") || s.startsWith("+ ") || s.startsWith("> ")
                || s.startsWith("• ")) {
            s = s.substring(2).trim();
        }
        return s.startsWith("[ ]") || StringUtils.startsWithIgnoreCase(s, "[x]") || s.startsWith("[-]") || s.startsWith("[~]");
    }

    private static void renderTaskItem(Manager targetManager, final Page page, String line, final int lineIndex,
            final Runnable onNotesChangedCallback, int leadingSpaces) {
        String s = line.trim();
        if (s.startsWith("- ") || s.startsWith("* ") || s.startsWith("+ ") || s.startsWith("> ")
                || s.startsWith("\u2022 ")) {
            s = s.substring(2).trim();
        }
        final boolean isCancelled = s.startsWith("[-]") || s.startsWith("[~]");
        final boolean isChecked = StringUtils.startsWithIgnoreCase(s, "[x]") || isCancelled;
        int closeBracket = s.indexOf(']');
        String taskLabel = closeBracket >= 0 ? s.substring(closeBracket + 1).trim() : s;
        if (isCancelled && taskLabel.length() > 0) {
            taskLabel = "[CANCELLED] " + taskLabel;
        }

        taskLabel = cleanMarkup(taskLabel);

        int level = (leadingSpaces / 2) + 1;
        int indentPx = (level - 1) * 16;

        final ThemedCheckboxField cb = new ThemedCheckboxField(taskLabel, isChecked);
        cb.srcLine = lineIndex;
        if (indentPx > 0) {
            cb.setMargin(0, 0, 0, indentPx);
        }
        if (page != null) {
            cb.setChangeListener(new FieldChangeListener() {
                public void fieldChanged(Field field, int context) {
                    boolean newChecked = cb.getChecked();
                    updateTaskInPageNotes(page, lineIndex, newChecked);
                    if (onNotesChangedCallback != null) {
                        onNotesChangedCallback.run();
                    }
                }
            });
        }
        targetManager.add(cb);
    }

    private static void updateTaskInPageNotes(Page page, int lineIdx, boolean checked) {
        if (page == null) {
            return;
        }
        Vector lines = StringUtils.splitLines(page.getNotes());
        if (lineIdx >= 0 && lineIdx < lines.size()) {
            String l = (String) lines.elementAt(lineIdx);
            String updated;
            if (checked) {
                if (l.indexOf("[ ]") >= 0) {
                    updated = StringUtils.replace(l, "[ ]", "[x]");
                } else {
                    updated = l;
                }
            } else {
                if (l.indexOf("[x]") >= 0) {
                    updated = StringUtils.replace(l, "[x]", "[ ]");
                } else if (l.indexOf("[X]") >= 0) {
                    updated = StringUtils.replace(l, "[X]", "[ ]");
                } else if (l.indexOf("[-]") >= 0) {
                    updated = StringUtils.replace(l, "[-]", "[ ]");
                } else if (l.indexOf("[~]") >= 0) {
                    updated = StringUtils.replace(l, "[~]", "[ ]");
                } else {
                    updated = l;
                }
            }
            lines.setElementAt(updated, lineIdx);
            StringBuffer sb = new StringBuffer(page.getNotes().length() + 8);
            for (int j = 0; j < lines.size(); j++) {
                sb.append((String) lines.elementAt(j));
                if (j < lines.size() - 1) {
                    sb.append("\n");
                }
            }
            page.setNotes(sb.toString());
            page.setModifiedTime(System.currentTimeMillis());
            NotebookStoreManager.getInstance().commitAsync();
        }
    }

    // ==========================================
    // Numbered List / Tags Detection
    // ==========================================
    private static boolean isNumberedListItem(String line) {
        if (line == null) {
            return false;
        }
        String s = line.trim();
        int dot = s.indexOf(". ");
        if (dot > 0 && dot <= 5) {
            return StringUtils.isDigits(s.substring(0, dot));
        }
        return false;
    }

    private static boolean isTagLine(String line) {
        if (line == null) {
            return false;
        }
        String s = line.trim().toLowerCase();
        return s.startsWith("[!]") || s.startsWith("[!]:") ||
                s.startsWith("[?]") || s.startsWith("[?]:") ||
                s.startsWith("[*]") || s.startsWith("[*]:") ||
                s.startsWith("[todo]") || s.startsWith("[idea]") || s.startsWith("[note]");
    }

    private static void renderTagLine(Manager targetManager, String line, int srcLineIdx) {
        String s = line.trim();
        String lower = s.toLowerCase();
        int closeBracket = s.indexOf(']');
        String tag = s.substring(0, closeBracket + 1);
        String rest = s.substring(closeBracket + 1).trim();
        if (rest.startsWith(":")) {
            rest = rest.substring(1).trim();
        }

        String displayTag;
        int lightColor;
        int darkColor;

        if (lower.startsWith("[!]")) {
            displayTag = "[!] IMPORTANT: ";
            lightColor = 0xB91C1C;
            darkColor = 0xF87171;
        } else if (lower.startsWith("[?]")) {
            displayTag = "[?] QUESTION: ";
            lightColor = 0x1D4ED8;
            darkColor = 0x60A5FA;
        } else if (lower.startsWith("[*]")) {
            displayTag = "[*] STAR: ";
            lightColor = 0xB45309;
            darkColor = 0xFBBF24;
        } else if (lower.startsWith("[idea]")) {
            displayTag = "[IDEA]: ";
            lightColor = 0x7E22CE;
            darkColor = 0xC084FC;
        } else {
            displayTag = tag + " ";
            lightColor = 0x1A5276;
            darkColor = 0x90CDF4;
        }

        // Build segments: bold coloured tag prefix + parsed rest
        Vector segments = new Vector();
        segments.addElement(new SpanSegment(displayTag, true, false, false, false, false, false));
        if (rest.length() > 0) {
            Vector restSegs = parseInlineSpans(rest);
            for (int k = 0; k < restSegs.size(); k++) {
                segments.addElement(restSegs.elementAt(k));
            }
        }

        RichParagraphField rpf = new RichParagraphField(segments, null, lightColor, darkColor);
        rpf.srcLine = srcLineIdx;
        targetManager.add(rpf);
    }

    // ==========================================
    // Image and Attachment Rendering
    // ==========================================
    private static void renderImage(Manager targetManager, final AttachmentStorageManager storage, final String imgName,
            int maxWidth) {
        Bitmap bmp = storage.loadAttachmentBitmap(imgName, maxWidth);
        if (bmp != null) {
            final String resolvedUrl = storage.resolveAttachmentUrl(imgName);
            BitmapField bf = new BitmapField(bmp, BitmapField.FOCUSABLE | Field.FIELD_HCENTER) {
                protected boolean navigationClick(int status, int time) {
                    String target = (resolvedUrl != null) ? resolvedUrl : imgName;
                    storage.openFileExternally(target);
                    return true;
                }
            };
            targetManager.add(bf);
            String displayCaption = imgName;
            if (displayCaption.startsWith("img_")) {
                int secondUnderscore = displayCaption.indexOf('_', 4);
                if (secondUnderscore > 0 && secondUnderscore + 1 < displayCaption.length()) {
                    displayCaption = displayCaption.substring(secondUnderscore + 1);
                }
            } else if (displayCaption.startsWith("file:///")) {
                int lastSlash = displayCaption.lastIndexOf('/');
                if (lastSlash >= 0 && lastSlash + 1 < displayCaption.length()) {
                    displayCaption = displayCaption.substring(lastSlash + 1);
                }
            }
            ThemedLabelField caption = new ThemedLabelField(displayCaption + " (Click image to open)", italicFont,
                    Field.FIELD_HCENTER | LabelField.FOCUSABLE, 0x7F8C8D, 0x94A3B8);
            targetManager.add(caption);
        } else {
            ThemedLabelField notFound = new ThemedLabelField("[Image Missing: " + imgName + "]", italicFont,
                    Field.FIELD_HCENTER | LabelField.FOCUSABLE, 0x7F8C8D, 0x94A3B8);
            targetManager.add(notFound);
        }
    }

    private static void renderAttachment(Manager targetManager, final AttachmentStorageManager storage,
            final String attRef) {
        final String resolvedUrl = storage.resolveAttachmentUrl(attRef);
        String displayName = attRef;
        if (displayName.startsWith("att_") || displayName.startsWith("img_")) {
            int secondUnderscore = displayName.indexOf('_', 4);
            if (secondUnderscore > 0 && secondUnderscore + 1 < displayName.length()) {
                displayName = displayName.substring(secondUnderscore + 1);
            }
        } else if (displayName.startsWith("file:///")) {
            int lastSlash = displayName.lastIndexOf('/');
            if (lastSlash >= 0 && lastSlash + 1 < displayName.length()) {
                displayName = displayName.substring(lastSlash + 1);
            }
        }

        String typeLabel = getAttachmentTypeLabel(attRef);
        ButtonField openBtn = new ButtonField("[" + typeLabel + "] " + displayName + "  [Open]",
                ButtonField.CONSUME_CLICK | Field.FIELD_HCENTER);
        openBtn.setChangeListener(new FieldChangeListener() {
            public void fieldChanged(Field field, int context) {
                String target = (resolvedUrl != null) ? resolvedUrl : attRef;
                storage.openFileExternally(target);
            }
        });
        targetManager.add(openBtn);
    }

    public static String getAttachmentTypeLabel(String name) {
        if (name == null) {
            return "Attachment";
        }
        String lower = name.toLowerCase();
        if (lower.endsWith(".mp3") || lower.endsWith(".amr") || lower.endsWith(".wav") ||
                lower.endsWith(".aac") || lower.endsWith(".m4a") || lower.endsWith(".wma") ||
                lower.endsWith(".mid") || lower.endsWith(".midi")) {
            return "Audio";
        } else if (lower.endsWith(".doc") || lower.endsWith(".docx") || lower.endsWith(".txt") ||
                lower.endsWith(".rtf")) {
            return "Document";
        } else if (lower.endsWith(".xls") || lower.endsWith(".xlsx") || lower.endsWith(".csv")) {
            return "Spreadsheet";
        } else if (lower.endsWith(".ppt") || lower.endsWith(".pptx")) {
            return "Presentation";
        } else if (lower.endsWith(".pdf")) {
            return "PDF";
        } else if (lower.endsWith(".mp4") || lower.endsWith(".3gp") || lower.endsWith(".avi") ||
                lower.endsWith(".wmv")) {
            return "Video";
        } else if (lower.endsWith(".zip") || lower.endsWith(".rar") || lower.endsWith(".tar") ||
                lower.endsWith(".gz")) {
            return "Archive";
        }
        return "Attachment";
    }

    private static void renderMixedLine(Manager targetManager, AttachmentStorageManager storage, String line,
            int maxWidth) {
        String lower = line.toLowerCase();
        String prefix = "[image:";
        int pLen = prefix.length();
        int start = 0;

        while (true) {
            int imgIdx = lower.indexOf(prefix, start);
            if (imgIdx < 0) {
                String remaining = line.substring(start).trim();
                if (remaining.length() > 0) {
                    renderStyledLine(targetManager, remaining);
                }
                break;
            }

            if (imgIdx > start) {
                String textBefore = line.substring(start, imgIdx).trim();
                if (textBefore.length() > 0) {
                    renderStyledLine(targetManager, textBefore);
                }
            }

            int endIdx = line.indexOf("]", imgIdx);
            if (endIdx < 0) {
                renderStyledLine(targetManager, line.substring(imgIdx));
                break;
            }

            String imgName = line.substring(imgIdx + pLen, endIdx).trim();
            renderImage(targetManager, storage, imgName, maxWidth);
            start = endIdx + 1;
        }
    }

    // ==========================================
    // Inline Styled Paragraph Rendering
    // ==========================================
    private static boolean hasInlineMarkup(String text) {
        return text.indexOf('*') >= 0 || text.indexOf('_') >= 0 || text.indexOf('~') >= 0
                || text.indexOf('=') >= 0 || text.indexOf('`') >= 0 || text.indexOf('<') >= 0
                || text.indexOf('[') >= 0;
    }

    /**
     * Renders a heading line, using rich inline formatting if the text contains
     * markup, or a fast ThemedLabelField otherwise.
     */
    private static void renderStyledHeading(Manager targetManager, String text, Font hFont,
            int lightColor, int darkColor, int srcLineIdx, boolean addSeparator) {
        if (hasInlineMarkup(text)) {
            Vector segments = parseInlineSpans(text);
            if (segments.size() == 0) {
                ThemedLabelField lbl = new ThemedLabelField(" ", hFont, LabelField.FOCUSABLE, lightColor, darkColor);
                lbl.srcLine = srcLineIdx;
                targetManager.add(lbl);
            } else {
                RichParagraphField rpf = new RichParagraphField(segments, hFont, lightColor, darkColor);
                rpf.srcLine = srcLineIdx;
                targetManager.add(rpf);
            }
        } else {
            ThemedLabelField lbl = new ThemedLabelField(text.length() > 0 ? text : " ", hFont,
                    LabelField.FOCUSABLE, lightColor, darkColor);
            lbl.srcLine = srcLineIdx;
            targetManager.add(lbl);
        }
        if (addSeparator) {
            targetManager.add(new ThemedSeparatorField());
        }
    }

    private static void renderStyledLine(Manager targetManager, String line) {
        renderStyledLine(targetManager, line, -1);
    }

    private static void renderStyledLine(Manager targetManager, String line, int srcLineIdx) {
        if (line == null || line.length() == 0) {
            ThemedLabelField spacer = new ThemedLabelField(" ", baseFont, LabelField.FOCUSABLE, 0x000000, 0xF1F5F9);
            spacer.srcLine = srcLineIdx;
            targetManager.add(spacer);
            return;
        }

        // Fast path: no markup characters at all
        boolean hasMarkup = line.indexOf('*') >= 0 || line.indexOf('_') >= 0 || line.indexOf('~') >= 0
                || line.indexOf('=') >= 0 || line.indexOf('`') >= 0 || line.indexOf('<') >= 0
                || line.indexOf('[') >= 0 || line.indexOf("http://") >= 0 || line.indexOf("https://") >= 0;
        if (!hasMarkup) {
            ThemedLabelField lbl = new ThemedLabelField(line, baseFont, LabelField.FOCUSABLE, 0x000000, 0xF1F5F9);
            lbl.srcLine = srcLineIdx;
            targetManager.add(lbl);
            return;
        }

        Vector segments = parseInlineSpans(line);
        int segCount = segments.size();

        if (segCount == 0) {
            ThemedLabelField spacer = new ThemedLabelField(" ", baseFont, LabelField.FOCUSABLE, 0x000000, 0xF1F5F9);
            spacer.srcLine = srcLineIdx;
            targetManager.add(spacer);
            return;
        }

        // Single plain segment — no complex wrapper needed
        if (segCount == 1) {
            SpanSegment seg = (SpanSegment) segments.elementAt(0);
            if (!seg.isUnderline && !seg.isStrike && !seg.isHighlight && !seg.isCode && !seg.isLink && !seg.isKbd) {
                ThemedLabelField lbl = new ThemedLabelField(seg.text, getFontForSegment(seg), LabelField.FOCUSABLE,
                        0x000000, 0xF1F5F9);
                lbl.srcLine = srcLineIdx;
                targetManager.add(lbl);
                return;
            }
        }

        // Multiple segments: render via custom word-wrapping paragraph field
        RichParagraphField rpf = new RichParagraphField(segments);
        rpf.srcLine = srcLineIdx;
        targetManager.add(rpf);
    }

    public static class SpanSegment {
        public String text;
        public boolean isBold;
        public boolean isItalic;
        public boolean isUnderline;
        public boolean isStrike;
        public boolean isHighlight;
        public boolean isCode;
        public boolean isLink;
        public boolean isKbd;
        public String linkUrl;

        public SpanSegment(String text, boolean bold, boolean italic, boolean underline,
                boolean strike, boolean highlight, boolean code) {
            this(text, bold, italic, underline, strike, highlight, code, false, false, null);
        }

        public SpanSegment(String text, boolean bold, boolean italic, boolean underline,
                boolean strike, boolean highlight, boolean code, boolean isLink) {
            this(text, bold, italic, underline, strike, highlight, code, isLink, false, null);
        }

        public SpanSegment(String text, boolean bold, boolean italic, boolean underline,
                boolean strike, boolean highlight, boolean code, boolean isLink, boolean isKbd, String linkUrl) {
            this.text = text;
            this.isBold = bold;
            this.isItalic = italic;
            this.isUnderline = underline;
            this.isStrike = strike;
            this.isHighlight = highlight;
            this.isCode = code;
            this.isLink = isLink;
            this.isKbd = isKbd;
            this.linkUrl = linkUrl;
        }
    }

    private static Font getFontForSegment(SpanSegment seg) {
        if (seg.isKbd || seg.isCode) {
            return monoFont;
        } else if (seg.isBold && seg.isItalic) {
            return boldItalicFont;
        } else if (seg.isBold) {
            return boldFont;
        } else if (seg.isItalic) {
            return italicFont;
        } else {
            return baseFont;
        }
    }

    /** Like getFontForSegment but always starts from boldFont (for table headers). */
    private static Font deriveBoldFont(SpanSegment seg) {
        if (seg.isKbd || seg.isCode) {
            return monoFont;
        } else if (seg.isItalic) {
            return boldItalicFont;
        } else {
            return boldFont;
        }
    }

    /**
     * Like getFontForSegment but derives bold/italic/etc relative to a base font override.
     * When baseOverride is null or baseFont, falls back to pre-cached fonts to eliminate runtime allocation.
     */
    private static Font getFontForSegmentWithBase(SpanSegment seg, Font baseOverride) {
        if (baseOverride == null || baseOverride == baseFont) {
            return getFontForSegment(seg);
        }
        if (seg.isKbd || seg.isCode) {
            return monoFont;
        }
        boolean b = seg.isBold;
        boolean it = seg.isItalic;
        if (baseOverride == h1Font) {
            if (b && it) return h1BoldItalic;
            if (it) return h1Italic;
            return h1Font;
        } else if (baseOverride == h2Font) {
            if (b && it) return h2BoldItalic;
            if (it) return h2Italic;
            return h2Font;
        } else if (baseOverride == h3Font) {
            if (b && it) return h3BoldItalic;
            if (it) return h3Italic;
            return h3Font;
        } else if (baseOverride == h4Font) {
            if (b && it) return h4BoldItalic;
            if (it) return h4Italic;
            return h4Font;
        } else if (baseOverride == h5Font) {
            if (b && it) return h5BoldItalic;
            if (it) return h5Italic;
            return h5Font;
        } else if (baseOverride == h6Font) {
            if (b) return h6Bold;
            return h6Font;
        }
        return baseOverride;
    }

    public static class RichParagraphField extends Field {
        private int cachedHeight;
        private Vector lineLayouts; // Vector of Vectors containing Word objects
        private Vector words;
        private Font baseFontOverride;
        private int lightColorOverride;
        private int darkColorOverride;
        private int focusedLine = 0;
        public int cursorCol = 0;
        /**
         * Source line index in the notes string this field was rendered from (-1 if
         * unknown).
         */
        public int srcLine = -1;

        public int getLineLength(int lineIdx) {
            if (lineLayouts == null || lineIdx < 0 || lineIdx >= lineLayouts.size()) return 0;
            Vector lineWords = (Vector) lineLayouts.elementAt(lineIdx);
            int len = 0;
            for (int w = 0; w < lineWords.size(); w++) {
                Word word = (Word) lineWords.elementAt(w);
                for (int f = 0; f < word.fragments.size(); f++) {
                    Fragment frag = (Fragment) word.fragments.elementAt(f);
                    len += frag.text.length();
                }
            }
            return len;
        }

        public int getCursorX(int lineIdx, int col) {
            if (lineLayouts == null || lineIdx < 0 || lineIdx >= lineLayouts.size()) return 0;
            Vector lineWords = (Vector) lineLayouts.elementAt(lineIdx);
            int remaining = col;
            int x = 0;
            for (int w = 0; w < lineWords.size(); w++) {
                Word word = (Word) lineWords.elementAt(w);
                for (int f = 0; f < word.fragments.size(); f++) {
                    Fragment frag = (Fragment) word.fragments.elementAt(f);
                    int fragLen = frag.text.length();
                    if (remaining <= fragLen) {
                        if (remaining > 0) {
                            x += frag.font.getAdvance(frag.text.substring(0, remaining));
                        }
                        return x;
                    } else {
                        x += frag.width;
                        remaining -= fragLen;
                    }
                }
            }
            return x;
        }

        private void drawRichCaret(Graphics g, int lineIdx, int col, int y, int fontH) {
            if (lineLayouts == null || lineIdx < 0 || lineIdx >= lineLayouts.size()) {
                drawCaret(g, 0, y, 0, fontH, false, null, null);
                return;
            }
            Vector lineWords = (Vector) lineLayouts.elementAt(lineIdx);
            int remaining = col;
            int x = 0;
            for (int w = 0; w < lineWords.size(); w++) {
                Word word = (Word) lineWords.elementAt(w);
                for (int f = 0; f < word.fragments.size(); f++) {
                    Fragment frag = (Fragment) word.fragments.elementAt(f);
                    int fragLen = frag.text.length();
                    if (remaining < fragLen) {
                        if (remaining > 0) {
                            x += frag.font.getAdvance(frag.text.substring(0, remaining));
                        }
                        String chStr = frag.text.substring(remaining, remaining + 1);
                        int charW = frag.font.getAdvance(chStr);
                        drawCaret(g, x, y, charW, fontH, true, chStr, frag.font);
                        return;
                    }
                    x += frag.width;
                    remaining -= fragLen;
                }
            }
            drawCaret(g, x, y, 0, fontH, false, null, null);
        }

        public int getTotalCharOffset() {
            int offset = 0;
            for (int l = 0; l < focusedLine; l++) {
                offset += getLineLength(l);
            }
            offset += cursorCol;
            return offset;
        }

        public void setTotalCharOffset(int totalOffset) {
            if (lineLayouts == null || lineLayouts.size() == 0) {
                focusedLine = 0;
                cursorCol = 0;
                if (getScreen() != null) {
                    invalidate();
                }
                return;
            }
            int remaining = totalOffset;
            for (int l = 0; l < lineLayouts.size(); l++) {
                int len = getLineLength(l);
                if (remaining <= len || l == lineLayouts.size() - 1) {
                    focusedLine = l;
                    cursorCol = Math.max(0, Math.min(remaining, len));
                    if (getScreen() != null) {
                        invalidate();
                    }
                    return;
                }
                remaining -= len;
            }
            if (getScreen() != null) {
                invalidate();
            }
        }

        public RichParagraphField(Vector segments) {
            this(segments, null, -1, -1);
        }

        /**
         * @param baseFontOverride if non-null, used as the base font (e.g. a heading font).
         * @param lightColorOverride if != -1, overrides the default light-mode text colour.
         * @param darkColorOverride if != -1, overrides the default dark-mode text colour.
         */
        public RichParagraphField(Vector segments, Font baseFontOverride, int lightColorOverride, int darkColorOverride) {
            super(Field.FOCUSABLE);
            this.baseFontOverride = baseFontOverride;
            this.lightColorOverride = lightColorOverride;
            this.darkColorOverride = darkColorOverride;
            buildWords(segments);
        }

        protected void onFocus(int direction) {
            super.onFocus(direction);
            int numLines = lineLayouts != null ? lineLayouts.size() : 1;
            if (numLines > 0) {
                if (direction > 0) {
                    focusedLine = 0;
                    cursorCol = 0;
                } else if (direction < 0) {
                    focusedLine = numLines - 1;
                    cursorCol = getLineLength(focusedLine);
                }
            }
            invalidate();
        }

        protected void onUnfocus() {
            super.onUnfocus();
            invalidate();
        }

        protected boolean navigationMovement(int dx, int dy, int status, int time) {
            int numLines = lineLayouts != null ? lineLayouts.size() : 1;
            if (dy > 0) {
                if (focusedLine < numLines - 1) {
                    focusedLine++;
                    int maxCol = getLineLength(focusedLine);
                    if (cursorCol > maxCol) cursorCol = maxCol;
                    invalidate();
                    ensureLineVisible(focusedLine);
                    return true;
                }
            } else if (dy < 0) {
                if (focusedLine > 0) {
                    focusedLine--;
                    int maxCol = getLineLength(focusedLine);
                    if (cursorCol > maxCol) cursorCol = maxCol;
                    invalidate();
                    ensureLineVisible(focusedLine);
                    return true;
                }
            }
            if (dx > 0) {
                int maxCol = getLineLength(focusedLine);
                if (cursorCol < maxCol) {
                    cursorCol = Math.min(cursorCol + dx, maxCol);
                    invalidate();
                    ensureLineVisible(focusedLine);
                    return true;
                } else if (focusedLine < numLines - 1) {
                    focusedLine++;
                    cursorCol = 0;
                    invalidate();
                    ensureLineVisible(focusedLine);
                    return true;
                }
            } else if (dx < 0) {
                if (cursorCol > 0) {
                    cursorCol = Math.max(cursorCol + dx, 0);
                    invalidate();
                    ensureLineVisible(focusedLine);
                    return true;
                } else if (focusedLine > 0) {
                    focusedLine--;
                    cursorCol = getLineLength(focusedLine);
                    invalidate();
                    ensureLineVisible(focusedLine);
                    return true;
                }
            }
            return super.navigationMovement(dx, dy, status, time);
        }

        private void ensureLineVisible(int line) {
            net.rim.device.api.ui.Screen scr = getScreen();
            if (scr != null) {
                int fontH = baseFontOverride != null ? baseFontOverride.getHeight() : baseFont.getHeight();
                int lineH = fontH + 4;
                int cx = getCursorX(line, cursorCol);
                scr.ensureRegionVisible(this, cx, 2 + line * lineH, 4, lineH);
            }
        }

        public void getFocusRect(XYRect rect) {
            int lineH = (baseFontOverride != null ? baseFontOverride.getHeight() : baseFont.getHeight()) + 4;
            rect.set(0, 2 + focusedLine * lineH, getWidth(), lineH);
        }

        protected void drawFocus(Graphics g, boolean on) {
            if (on) {
                int fontH = baseFontOverride != null ? baseFontOverride.getHeight() : baseFont.getHeight();
                int lineH = fontH + 4;
                int y = 2 + focusedLine * lineH;
                drawRichCaret(g, focusedLine, cursorCol, y, fontH);
            }
        }

        private void buildWords(Vector segments) {
            words = new Vector();
            Word currentWord = new Word();

            for (int s = 0; s < segments.size(); s++) {
                SpanSegment seg = (SpanSegment) segments.elementAt(s);
                String text = seg.text;
                Font f = getFontForSegmentWithBase(seg, baseFontOverride);

                int len = text.length();
                int i = 0;
                while (i < len) {
                    int nextSpace = text.indexOf(' ', i);
                    String chunk;
                    if (nextSpace >= 0) {
                        chunk = text.substring(i, nextSpace + 1);
                        i = nextSpace + 1;
                    } else {
                        chunk = text.substring(i);
                        i = len;
                    }

                    currentWord.addFragment(chunk, f, seg.isUnderline, seg.isStrike, seg.isHighlight, seg.isCode, seg.isLink);

                    if (chunk.endsWith(" ")) {
                        words.addElement(currentWord);
                        currentWord = new Word();
                    }
                }
            }
            if (currentWord.fragments.size() > 0) {
                words.addElement(currentWord);
            }
        }

        public int getPreferredWidth() {
            return Graphics.getScreenWidth();
        }

        public int getPreferredHeight() {
            return cachedHeight;
        }

        protected void layout(int width, int height) {
            lineLayouts = new Vector();
            Vector currentLineWords = new Vector();
            int currentLineWidth = 0;

            for (int w = 0; w < words.size(); w++) {
                Word word = (Word) words.elementAt(w);

                if (currentLineWidth + word.totalWidth > width && currentLineWidth > 0) {
                    lineLayouts.addElement(currentLineWords);
                    currentLineWords = new Vector();
                    currentLineWidth = 0;
                }

                currentLineWords.addElement(word);
                currentLineWidth += word.totalWidth;
            }

            if (currentLineWords.size() > 0) {
                lineLayouts.addElement(currentLineWords);
            }

            cachedHeight = lineLayouts.size() * ((baseFontOverride != null ? baseFontOverride.getHeight() : baseFont.getHeight()) + 4);
            setExtent(width, cachedHeight);
        }

        protected void paint(Graphics g) {
            boolean dark = AppSettings.getInstance().isDarkMode();
            int defaultTextColor;
            if (lightColorOverride != -1 || darkColorOverride != -1) {
                defaultTextColor = dark
                    ? (darkColorOverride != -1 ? darkColorOverride : 0xF1F5F9)
                    : (lightColorOverride != -1 ? lightColorOverride : 0x000000);
            } else {
                defaultTextColor = dark ? 0xF1F5F9 : 0x000000;
            }
            int codeTextColor = dark ? 0xFB7185 : 0x990000;
            int highlightTextColor = dark ? 0xFEF08A : 0x000000;
            int linkTextColor = dark ? 0x60A5FA : 0x1D4ED8;
            int lineH = (baseFontOverride != null ? baseFontOverride.getHeight() : baseFont.getHeight()) + 4;
            XYRect clip = g.getClippingRect();
            int clipY = clip != null ? clip.y : 0;
            int clipBottom = clip != null ? (clip.y + clip.height) : 32000;

            int y = 2;
            int numLines = lineLayouts.size();
            for (int l = 0; l < numLines; l++) {
                if (y + lineH < clipY) {
                    y += lineH;
                    continue;
                }
                if (y > clipBottom) {
                    break;
                }
                Vector lineWords = (Vector) lineLayouts.elementAt(l);
                int x = 0;
                int numWords = lineWords.size();
                for (int w = 0; w < numWords; w++) {
                    Word word = (Word) lineWords.elementAt(w);
                    int numFrags = word.fragments.size();
                    for (int f = 0; f < numFrags; f++) {
                        Fragment frag = (Fragment) word.fragments.elementAt(f);
                        int fontH = frag.font.getHeight();

                        // Highlight background
                        if (frag.isHighlight) {
                            g.setColor(dark ? 0x785B00 : 0xFFF3A8);
                            g.fillRect(x, y - 1, frag.width, fontH + 2);
                        } else if (frag.isCode) {
                            g.setColor(dark ? 0x27272A : 0xECEFF1);
                            g.fillRect(x, y - 1, frag.width, fontH + 2);
                        }

                        if (frag.isLink) {
                            g.setColor(linkTextColor);
                        } else if (frag.isHighlight) {
                            g.setColor(highlightTextColor);
                        } else if (frag.isCode) {
                            g.setColor(codeTextColor);
                        } else {
                            g.setColor(defaultTextColor);
                        }
                        g.setFont(frag.font);
                        g.drawText(frag.text, x, y);

                        // Underline or link underline
                        if (frag.isUnderline || frag.isLink) {
                            g.setColor(frag.isLink ? linkTextColor : defaultTextColor);
                            g.drawLine(x, y + fontH - 1, x + frag.width, y + fontH - 1);
                        }

                        // Strikethrough
                        if (frag.isStrike) {
                            g.setColor(dark ? 0x94A3B8 : 0x777777);
                            g.drawLine(x, y + (fontH / 2), x + frag.width, y + (fontH / 2));
                        }

                        x += frag.width;
                    }
                }
                y += lineH;
            }
        }
    }

    private static class Word {
        public Vector fragments = new Vector();
        public int totalWidth = 0;

        public void addFragment(String text, Font font, boolean isUnderline, boolean isStrike,
                boolean isHighlight, boolean isCode, boolean isLink) {
            int maxW = SCREEN_WIDTH - 20;
            if (maxW <= 0) maxW = 200;
            int w = font.getAdvance(text);
            if (w <= maxW || text.length() <= 3) {
                fragments.addElement(new Fragment(text, font, w, isUnderline, isStrike, isHighlight, isCode, isLink));
                totalWidth += w;
            } else {
                int start = 0;
                for (int c = 1; c <= text.length(); c++) {
                    String sub = text.substring(start, c);
                    if (font.getAdvance(sub) > maxW && c > start + 1) {
                        String part = text.substring(start, c - 1);
                        int pw = font.getAdvance(part);
                        fragments.addElement(new Fragment(part, font, pw, isUnderline, isStrike, isHighlight, isCode, isLink));
                        totalWidth += pw;
                        start = c - 1;
                    }
                }
                if (start < text.length()) {
                    String part = text.substring(start);
                    int pw = font.getAdvance(part);
                    fragments.addElement(new Fragment(part, font, pw, isUnderline, isStrike, isHighlight, isCode, isLink));
                    totalWidth += pw;
                }
            }
        }
    }

    private static class Fragment {
        public String text;
        public Font font;
        public int width;
        public boolean isUnderline;
        public boolean isStrike;
        public boolean isHighlight;
        public boolean isCode;
        public boolean isLink;

        public Fragment(String text, Font font, int width, boolean isUnderline, boolean isStrike,
                boolean isHighlight, boolean isCode, boolean isLink) {
            this.text = text;
            this.font = font;
            this.width = width;
            this.isUnderline = isUnderline;
            this.isStrike = isStrike;
            this.isHighlight = isHighlight;
            this.isCode = isCode;
            this.isLink = isLink;
        }
    }

    /**
     * Parses a line for inline spans: bold (*** or **), italic (*), underline (__),
     * strikethrough (~~), highlight (==), inline code (`), kbd (<kbd>), and links ([text](url)).
     * Fast-paths lines without markup for zero-overhead parsing on plain text.
     */
    public static Vector parseInlineSpans(String line) {
        if (line == null || line.length() == 0) {
            return new Vector(0);
        }
        if (!hasInlineMarkup(line)) {
            Vector segs = new Vector(1);
            segs.addElement(new SpanSegment(line, false, false, false, false, false, false, false));
            return segs;
        }

        Vector segments = new Vector();
        int len = line.length();
        int i = 0;
        boolean bold = false;
        boolean italic = false;
        boolean underline = false;
        boolean strike = false;
        boolean highlight = false;
        boolean code = false;
        StringBuffer current = new StringBuffer();

        while (i < len) {
            char ch = line.charAt(i);

            // Inside a code span: everything is literal until closing backtick
            if (code) {
                if (ch == '`') {
                    if (current.length() > 0) {
                        segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, true, false));
                        current = new StringBuffer();
                    }
                    code = false;
                    i++;
                } else {
                    current.append(ch);
                    i++;
                }
                continue;
            }

            // *** Bold + Italic
            if (i + 2 < len && ch == '*' && line.charAt(i + 1) == '*' && line.charAt(i + 2) == '*') {
                if (current.length() > 0) {
                    segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                    current = new StringBuffer();
                }
                // Toggle: if both on turn both off; otherwise turn both on
                if (bold && italic) { bold = false; italic = false; }
                else { bold = true; italic = true; }
                i += 3;
            } else if (i + 1 < len && ch == '*' && line.charAt(i + 1) == '*') {
                // ** Bold
                if (current.length() > 0) {
                    segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                    current = new StringBuffer();
                }
                bold = !bold;
                i += 2;
            } else if (i + 1 < len && ch == '_' && line.charAt(i + 1) == '_') {
                // __ Underline
                if (current.length() > 0) {
                    segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                    current = new StringBuffer();
                }
                underline = !underline;
                i += 2;
            } else if (i + 1 < len && ch == '~' && line.charAt(i + 1) == '~') {
                // ~~ Strikethrough
                if (current.length() > 0) {
                    segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                    current = new StringBuffer();
                }
                strike = !strike;
                i += 2;
            } else if (i + 1 < len && ch == '=' && line.charAt(i + 1) == '=') {
                // == Highlight
                if (current.length() > 0) {
                    segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                    current = new StringBuffer();
                }
                highlight = !highlight;
                i += 2;
            } else if (i + 4 < len && line.substring(i, i + 5).equalsIgnoreCase("<kbd>")) {
                // <kbd> ... </kbd> keyboard key — scan to closing tag
                if (current.length() > 0) {
                    segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                    current = new StringBuffer();
                }
                i += 5;
                int kbdEnd = -1;
                for (int k = i; k <= len - 6; k++) {
                    if (line.substring(k, k + 6).equalsIgnoreCase("</kbd>")) {
                        kbdEnd = k;
                        break;
                    }
                }
                if (kbdEnd >= i) {
                    String kbdText = line.substring(i, kbdEnd);
                    segments.addElement(new SpanSegment(kbdText, false, false, false, false, true, true, false, true, null));
                    i = kbdEnd + 6;
                }
                // else no closing tag: skip
            } else if (ch == '`') {
                // ` Start inline code span
                if (current.length() > 0) {
                    segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                    current = new StringBuffer();
                }
                code = true;
                i++;
            } else if (ch == '[' && line.indexOf("](", i) > i && line.indexOf(')', line.indexOf("](", i)) > 0) {
                // Inline link [text](url) — parse inner text for formatting
                int mid = line.indexOf("](", i);
                int close = line.indexOf(')', mid);
                if (current.length() > 0) {
                    segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                    current = new StringBuffer();
                }
                String linkText = line.substring(i + 1, mid);
                String linkUrl = line.substring(mid + 2, close);
                Vector innerSegs = parseInlineSpans(linkText);
                for (int k = 0; k < innerSegs.size(); k++) {
                    SpanSegment inner = (SpanSegment) innerSegs.elementAt(k);
                    segments.addElement(new SpanSegment(inner.text, inner.isBold, inner.isItalic,
                            true, inner.isStrike, inner.isHighlight, inner.isCode, true, inner.isKbd, linkUrl));
                }
                i = close + 1;
            } else if (ch == '*') {
                // Single * — italic, BUT only if not an isolated math operator (space on both sides)
                boolean prevSpace = (i == 0) || (line.charAt(i - 1) == ' ');
                boolean nextSpace = (i + 1 >= len) || (line.charAt(i + 1) == ' ');
                if (prevSpace && nextSpace) {
                    current.append(ch);
                    i++;
                } else {
                    if (current.length() > 0) {
                        segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, false, false));
                        current = new StringBuffer();
                    }
                    italic = !italic;
                    i++;
                }
            } else {
                current.append(ch);
                i++;
            }
        }

        if (current.length() > 0) {
            segments.addElement(new SpanSegment(current.toString(), bold, italic, underline, strike, highlight, code, false));
        }

        return segments;
    }

    /**
     * Strips formatting markers for plain text labels (such as native CheckboxField).
     */
    public static String cleanMarkup(String text) {
        if (text == null || text.length() == 0) {
            return "";
        }
        if (!hasInlineMarkup(text)) {
            return text;
        }
        StringBuffer sb = new StringBuffer(text.length());
        int len = text.length();
        int i = 0;
        while (i < len) {
            char c = text.charAt(i);
            if (c == '*' || c == '_' || c == '~' || c == '=' || c == '`') {
                i++;
            } else if (c == '<' && i + 4 < len
                    && (text.charAt(i + 1) == 'k' || text.charAt(i + 1) == 'K')
                    && (text.charAt(i + 2) == 'b' || text.charAt(i + 2) == 'B')
                    && (text.charAt(i + 3) == 'd' || text.charAt(i + 3) == 'D')
                    && text.charAt(i + 4) == '>') {
                i += 5;
            } else if (c == '<' && i + 5 < len && text.charAt(i + 1) == '/'
                    && (text.charAt(i + 2) == 'k' || text.charAt(i + 2) == 'K')
                    && (text.charAt(i + 3) == 'b' || text.charAt(i + 3) == 'B')
                    && (text.charAt(i + 4) == 'd' || text.charAt(i + 4) == 'D')
                    && text.charAt(i + 5) == '>') {
                i += 6;
            } else if (c == '[' && text.indexOf("](", i) > i && text.indexOf(')', text.indexOf("](", i)) > 0) {
                int mid = text.indexOf("](", i);
                int close = text.indexOf(')', mid);
                sb.append(text.substring(i + 1, mid));
                i = close + 1;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    /**
     * Maps a clean/rendered character offset back to the raw markdown line character offset.
     */
    public static int mapCleanOffsetToRaw(String rawText, int cleanOffset) {
        if (rawText == null || cleanOffset <= 0) {
            return 0;
        }
        if (!hasInlineMarkup(rawText)) {
            return Math.min(cleanOffset, rawText.length());
        }
        int len = rawText.length();
        int rawIdx = 0;
        int cleanIdx = 0;
        while (rawIdx < len && cleanIdx < cleanOffset) {
            char c = rawText.charAt(rawIdx);
            if (c == '*' || c == '_' || c == '~' || c == '=' || c == '`') {
                rawIdx++;
            } else if (c == '<' && rawIdx + 4 < len
                    && (rawText.charAt(rawIdx + 1) == 'k' || rawText.charAt(rawIdx + 1) == 'K')
                    && (rawText.charAt(rawIdx + 2) == 'b' || rawText.charAt(rawIdx + 2) == 'B')
                    && (rawText.charAt(rawIdx + 3) == 'd' || rawText.charAt(rawIdx + 3) == 'D')
                    && rawText.charAt(rawIdx + 4) == '>') {
                rawIdx += 5;
            } else if (c == '<' && rawIdx + 5 < len && rawText.charAt(rawIdx + 1) == '/'
                    && (rawText.charAt(rawIdx + 2) == 'k' || rawText.charAt(rawIdx + 2) == 'K')
                    && (rawText.charAt(rawIdx + 3) == 'b' || rawText.charAt(rawIdx + 3) == 'B')
                    && (rawText.charAt(rawIdx + 4) == 'd' || rawText.charAt(rawIdx + 4) == 'D')
                    && rawText.charAt(rawIdx + 5) == '>') {
                rawIdx += 6;
            } else if (c == '[' && rawText.indexOf("](", rawIdx) > rawIdx && rawText.indexOf(')', rawText.indexOf("](", rawIdx)) > 0) {
                int mid = rawText.indexOf("](", rawIdx);
                int close = rawText.indexOf(')', mid);
                String linkText = rawText.substring(rawIdx + 1, mid);
                int remainingInLink = cleanOffset - cleanIdx;
                if (remainingInLink <= linkText.length()) {
                    return (rawIdx + 1) + remainingInLink;
                } else {
                    cleanIdx += linkText.length();
                    rawIdx = close + 1;
                }
            } else {
                rawIdx++;
                cleanIdx++;
            }
        }
        return Math.min(rawIdx, len);
    }

    /**
     * Maps a raw markdown line character offset to the clean/rendered character offset.
     */
    public static int mapRawOffsetToClean(String rawText, int rawOffset) {
        if (rawText == null || rawOffset <= 0) {
            return 0;
        }
        if (!hasInlineMarkup(rawText)) {
            return Math.min(rawOffset, rawText.length());
        }
        int len = Math.min(rawOffset, rawText.length());
        int cleanIdx = 0;
        int i = 0;
        while (i < len) {
            char c = rawText.charAt(i);
            if (c == '*' || c == '_' || c == '~' || c == '=' || c == '`') {
                i++;
            } else if (c == '<' && i + 4 < len
                    && (rawText.charAt(i + 1) == 'k' || rawText.charAt(i + 1) == 'K')
                    && (rawText.charAt(i + 2) == 'b' || rawText.charAt(i + 2) == 'B')
                    && (rawText.charAt(i + 3) == 'd' || rawText.charAt(i + 3) == 'D')
                    && rawText.charAt(i + 4) == '>') {
                i += 5;
            } else if (c == '<' && i + 5 < len && rawText.charAt(i + 1) == '/'
                    && (rawText.charAt(i + 2) == 'k' || rawText.charAt(i + 2) == 'K')
                    && (rawText.charAt(i + 3) == 'b' || rawText.charAt(i + 3) == 'B')
                    && (rawText.charAt(i + 4) == 'd' || rawText.charAt(i + 4) == 'D')
                    && rawText.charAt(i + 5) == '>') {
                i += 6;
            } else if (c == '[' && rawText.indexOf("](", i) > i && rawText.indexOf(')', rawText.indexOf("](", i)) > 0) {
                int mid = rawText.indexOf("](", i);
                int close = rawText.indexOf(')', mid);
                if (len <= mid) {
                    cleanIdx += (len - (i + 1));
                    break;
                } else if (len <= close) {
                    cleanIdx += (mid - (i + 1));
                    break;
                } else {
                    cleanIdx += (mid - (i + 1));
                    i = close + 1;
                }
            } else {
                cleanIdx++;
                i++;
            }
        }
        return cleanIdx;
    }
}
