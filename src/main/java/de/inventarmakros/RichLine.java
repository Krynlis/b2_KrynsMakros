package de.inventarmakros;

import java.awt.Color;
import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

/** Wrapped text. Keep interactive runs only for the open world chat. */
record RichLine(String text,List<Run> runs) implements FormattedCharSequence {
    record Run(int start,Style style) {}
    private static final List<Run> PLAIN=List.of(new Run(0,Style.EMPTY));
    static RichLine plain(String text) { return new RichLine(text,PLAIN); }
    static final FontRenderContext CONTEXT=new FontRenderContext(null,true,true);
    private static final Font SYMBOLS=new Font("Segoe UI Symbol",Font.PLAIN,1);
    private static final Font EMOJI=new Font("Segoe UI Emoji",Font.PLAIN,1);
    private static final Font UNICODE=new Font(Font.DIALOG,Font.PLAIN,1);

    static RichLine read(FormattedCharSequence sequence) {
        return read(sequence,false);
    }

    static RichLine read(FormattedCharSequence sequence,boolean interactive) {
        var text=new StringBuilder();
        var runs=new ArrayList<Run>();
        sequence.accept(new FormattedCharSink() {
            Style last;
            @Override public boolean accept(int index,Style style,int cp) {
                if (cp=='\r') return true;
                if (style!=last) {
                    var visible=interactive?style:Style.EMPTY.withColor(style.getColor()).withBold(style.isBold())
                        .withItalic(style.isItalic()).withUnderlined(style.isUnderlined())
                        .withStrikethrough(style.isStrikethrough());
                    if (runs.isEmpty() || !runs.getLast().style.equals(visible)) runs.add(new Run(text.length(),visible));
                    last=style;
                }
                text.appendCodePoint(style.isObfuscated() && !Character.isWhitespace(cp)?'•':cp);
                return true;
            }
        });
        return new RichLine(text.toString(),List.copyOf(runs));
    }

    @Override public boolean accept(FormattedCharSink sink) {
        int run=0;
        for (int i=0;i<text.length();) {
            if (run+1<runs.size() && runs.get(run+1).start==i) run++;
            int cp=text.codePointAt(i);
            if (!sink.accept(i,runs.get(run).style,cp)) return false;
            i+=Character.charCount(cp);
        }
        return true;
    }

    Style styleAt(Font font,float size,int width,float x) {
        if (text.isBlank() || x<0 || x>=width) return null;
        TextLayout layout=layout(font,size,0xFFFFFF);
        var bounds=layout.getBounds();
        double left=Math.min(0,bounds.getMinX());
        double right=Math.max(layout.getVisibleAdvance(),bounds.getMaxX());
        double scale=Math.min(1,(width-1)/Math.max(1,right-left));
        float local=(float)((x-0.5)/scale+left);
        if (local<0 || local>=layout.getVisibleAdvance()) return null;
        int index=layout.hitTestChar(local,0).getCharIndex();
        for (int i=runs.size()-1;i>=0;i--) if (runs.get(i).start<=index) return runs.get(i).style;
        return null;
    }

    private RichLine part(int first,int end) {
        if (first==0 && end==text.length()) return this;
        var selected=new ArrayList<Run>();
        int lo=0,hi=runs.size();
        while (lo+1<hi) {
            int mid=(lo+hi)>>>1;
            if (runs.get(mid).start<=first) lo=mid;
            else hi=mid;
        }
        for (int i=lo;i<runs.size();i++) {
            Run r=runs.get(i);
            if (r.start>=end) break;
            selected.add(new Run(Math.max(0,r.start-first),r.style));
        }
        return new RichLine(text.substring(first,end),List.copyOf(selected));
    }

    // Break the message using the same advances and bold faces that will be drawn.
    List<FormattedCharSequence> wrap(Font font,float size,int width) {
        var result=new ArrayList<FormattedCharSequence>();
        for (int first=0;first<=text.length();) {
            int end=text.indexOf('\n',first);
            if (end<0) end=text.length();
            var paragraph=part(first,end);
            if (paragraph.text.isEmpty()) result.add(paragraph);
            else {
                var measurer=new LineBreakMeasurer(paragraph.styled(font,size,0xFFFFFF).getIterator(),CONTEXT);
                int length=paragraph.text.length();
                for (int pos=0;pos<length;) {
                    int next=measurer.nextOffset(Math.max(1,width));
                    if (next<=pos) next=paragraph.text.offsetByCodePoints(pos,1);
                    if (next<length && Character.isLowSurrogate(paragraph.text.charAt(next))) next++;
                    result.add(paragraph.part(pos,next));
                    pos=next;
                    measurer.setPosition(next);
                }
            }
            first=end+1;
        }
        return List.copyOf(result);
    }

    TextLayout layout(Font font,float size,int color) {
        return new TextLayout(styled(font,size,color).getIterator(),CONTEXT);
    }

    private AttributedString styled(Font font,float size,int color) {
        var out=new AttributedString(text);
        for (int i=0;i<runs.size();i++) {
            Run run=runs.get(i);
            Style style=run.style;
            int first=run.start,end=i+1<runs.size()?runs.get(i+1).start:text.length();
            if (end<=first) continue;
            int rgb=style.getColor()==null?color:style.getColor().getValue();
            out.addAttribute(TextAttribute.FOREGROUND,new Color(rgb),first,end);
            if (style.isUnderlined()) out.addAttribute(TextAttribute.UNDERLINE,TextAttribute.UNDERLINE_ON,first,end);
            if (style.isStrikethrough()) out.addAttribute(TextAttribute.STRIKETHROUGH,TextAttribute.STRIKETHROUGH_ON,first,end);
            Font face=variant(font,style.isBold(),style.isItalic(),size);
            out.addAttribute(TextAttribute.FONT,face,first,end);
            for (int j=first;j<end;) {
                int cp=text.codePointAt(j);
                int next=j+Character.charCount(cp);
                if (!face.canDisplay(cp)) {
                    Font other=SYMBOLS.canDisplay(cp)?SYMBOLS:EMOJI.canDisplay(cp)?EMOJI:UNICODE;
                    out.addAttribute(TextAttribute.FONT,other.deriveFont(face.getStyle(),size),j,next);
                }
                j=next;
            }
        }
        return out;
    }

    private static Font variant(Font font,boolean bold,boolean italic,float size) {
        int flags=italic?Font.ITALIC:Font.PLAIN;
        if (bold && !font.getFontName(java.util.Locale.ROOT).contains("Black")) flags|=Font.BOLD;
        // A system family exposes its real bold/italic files. Standalone TTFs can derive a weight.
        if (flags!=0) {
            String family=font.getFamily(java.util.Locale.ROOT);
            var installed=new Font(family,flags,1);
            if (installed.getFamily(java.util.Locale.ROOT).equals(family)) return installed.deriveFont(size);
        }
        return font.deriveFont(flags,size);
    }
}
