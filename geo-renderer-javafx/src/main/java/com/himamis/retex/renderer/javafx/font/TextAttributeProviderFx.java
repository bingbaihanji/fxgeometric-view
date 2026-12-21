package com.himamis.retex.renderer.javafx.font;

import com.himamis.retex.renderer.share.platform.font.TextAttribute;
import com.himamis.retex.renderer.share.platform.font.TextAttributeProvider;

/**
 * JavaFX 文本属性提供器: 提供 retex 排版需要的字距与连字属性常量.
 */
public class TextAttributeProviderFx implements TextAttributeProvider {

    private static final TextAttributeFx KERNING = new TextAttributeFx("KERNING");
    private static final TextAttributeFx LIGATURES = new TextAttributeFx("LIGATURES");
    private static final TextAttributeFx UNDERLINE = new TextAttributeFx("UNDERLINE");
    private static final TextAttributeFx STRIKETHROUGH = new TextAttributeFx("STRIKETHROUGH");
    private static final TextAttributeFx WEIGHT = new TextAttributeFx("WEIGHT");
    private static final TextAttributeFx POSTURE = new TextAttributeFx("POSTURE");
    private static final TextAttributeFx FAMILY = new TextAttributeFx("FAMILY");
    private static final TextAttributeFx SIZE = new TextAttributeFx("SIZE");

    @Override
    public TextAttribute getTextAttribute(String name) {
        if (name == null) {
            return null;
        }
        switch (name) {
            case "KERNING":
                return KERNING;
            case "LIGATURES":
                return LIGATURES;
            case "UNDERLINE":
                return UNDERLINE;
            case "STRIKETHROUGH":
                return STRIKETHROUGH;
            case "WEIGHT":
                return WEIGHT;
            case "POSTURE":
                return POSTURE;
            case "FAMILY":
                return FAMILY;
            case "SIZE":
                return SIZE;
            default:
                return null;
        }
    }

    @Override
    public Integer getTextAttributeValue(String name) {
        if (name == null) {
            return null;
        }
        switch (name) {
            case "KERNING_ON":
                return 1;
            case "LIGATURES_ON":
                return 1;
            case "UNDERLINE_ON":
                return 1;
            case "STRIKETHROUGH_ON":
                return 1;
            case "WEIGHT_REGULAR":
                return 0;
            case "WEIGHT_BOLD":
                return 2;
            case "POSTURE_REGULAR":
                return 0;
            case "POSTURE_ITALIC":
                return 1;
            default:
                return null;
        }
    }
}
