package com.bingbaihanji.gfv.export;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;

/**
 * 纯 Java TrueType 字体轮廓解析器 (禁止 AWT 字体与 ImageIO 依赖).
 * <p>
 * 从 classpath 读取 retex 内置 TTF 资源, 解析 head/maxp/hhea/hmtx/cmap/loca/glyf 表,
 * 提供 Unicode 码点到字形编号的映射, 字形轮廓 (二次贝塞尔曲线, 坐标单位为 font units,
 * winding rule 为 {@link GPathIterator#WIND_NON_ZERO}) 与水平前进宽度.
 * 仅支持 TrueType 轮廓 (glyf), 遇到 CFF 字体, 不支持的复合字形点匹配, 缺失资源或损坏数据时
 * 抛出 {@link IllegalStateException}, 由调用方回退到图像渲染.
 */
final class GfvTrueTypeFont {

    // retex 内置字体资源根路径
    private static final String RESOURCE_ROOT = "/com/himamis/retex/renderer/javafx/";

    // sfnt 版本: TrueType 1.0
    private static final int SFNT_TRUETYPE = 0x00010000;

    // sfnt 版本: Apple 'true'
    private static final int SFNT_APPLE_TRUE = 0x74727565;

    // 复合字形最大嵌套深度, 防止异常字体造成无限递归
    private static final int MAX_COMPOSITE_DEPTH = 16;

    // 单个复合字形的最大组件数量
    private static final int MAX_COMPONENTS = 4096;

    // 单个简单字形的最大点数
    private static final int MAX_POINTS = 200000;

    // 复合字形标志位: 参数为 16 位而非 8 位
    private static final int FLAG_ARG_1_AND_2_ARE_WORDS = 0x0001;

    // 复合字形标志位: 参数为 xy 偏移而非点索引匹配
    private static final int FLAG_ARGS_ARE_XY_VALUES = 0x0002;

    // 复合字形标志位: 存在 2x2 或等比缩放
    private static final int FLAG_WE_HAVE_A_SCALE = 0x0008;

    // 复合字形标志位: 后续仍有组件
    private static final int FLAG_MORE_COMPONENTS = 0x0020;

    // 复合字形标志位: 存在独立的 x/y 缩放
    private static final int FLAG_WE_HAVE_AN_X_AND_Y_SCALE = 0x0040;

    // 复合字形标志位: 存在完整 2x2 变换矩阵
    private static final int FLAG_WE_HAVE_A_TWO_BY_TWO = 0x0080;

    // 复合字形标志位: 组件后跟随指令数据
    private static final int FLAG_WE_HAVE_INSTRUCTIONS = 0x0100;

    // 复合字形标志位: 组件偏移按组件变换缩放 (Apple 语义)
    private static final int FLAG_SCALED_COMPONENT_OFFSET = 0x0800;

    // 复合字形标志位: 组件偏移不缩放 (Microsoft 语义)
    private static final int FLAG_UNSCALED_COMPONENT_OFFSET = 0x1000;

    // 简单字形标志位: 点在曲线上
    private static final int POINT_ON_CURVE = 0x01;

    // 简单字形标志位: x 坐标为 1 字节短向量
    private static final int POINT_X_SHORT = 0x02;

    // 简单字形标志位: y 坐标为 1 字节短向量
    private static final int POINT_Y_SHORT = 0x04;

    // 简单字形标志位: 后续标志字节重复
    private static final int POINT_REPEAT = 0x08;

    // 简单字形标志位: x 不变或短向量为正
    private static final int POINT_X_SAME_OR_POSITIVE = 0x10;

    // 简单字形标志位: y 不变或短向量为正
    private static final int POINT_Y_SAME_OR_POSITIVE = 0x20;

    // 解析后的字体缓存, 按资源名复用
    private static final ConcurrentHashMap<String, GfvTrueTypeFont> FONT_CACHE =
            new ConcurrentHashMap<>();

    // 原始 TTF 文件字节
    private final byte[] data;

    // head.unitsPerEm: 每 em 的字体单位数
    private final int unitsPerEm;

    // maxp.numGlyphs: 字形总数
    private final int numGlyphs;

    // hhea.numberOfHMetrics: hmtx 中完整 longHorMetric 项的数量
    private final int numberOfHMetrics;

    // hmtx 表在文件中的起始偏移
    private final int hmtxOffset;

    // loca 解析后的字形数据绝对起始偏移数组, 长度为 numGlyphs + 1
    private final int[] glyphOffsets;

    // cmap 表解析结果
    private final Cmap cmap;

    // 字形轮廓缓存, 键为字形编号
    private final ConcurrentHashMap<Integer, Glyph> glyphCache = new ConcurrentHashMap<>();

    /**
     * 解析 TTF 字节数据.
     *
     * @param data TTF 文件字节
     */
    private GfvTrueTypeFont(byte[] data) {
        if (data == null || data.length < 12) {
            throw new IllegalStateException("TrueType 字体数据为空或过短");
        }
        this.data = data;
        long version = u32(0, data.length);
        if (version != SFNT_TRUETYPE && version != SFNT_APPLE_TRUE) {
            throw new IllegalStateException("不支持的字体格式: 0x" + Long.toHexString(version));
        }
        Map<String, TableRecord> tables = parseTableDirectory();
        TableRecord head = requireTable(tables, "head", 54);
        TableRecord maxp = requireTable(tables, "maxp", 6);
        TableRecord hhea = requireTable(tables, "hhea", 36);
        TableRecord hmtx = requireTable(tables, "hmtx", 1);
        TableRecord cmapTable = requireTable(tables, "cmap", 4);
        TableRecord loca = requireTable(tables, "loca", 1);
        TableRecord glyf = requireTable(tables, "glyf", 0);

        int parsedUnitsPerEm = u16(head.offset + 18, head.offset + head.length);
        if (parsedUnitsPerEm == 0 || parsedUnitsPerEm > 16384) {
            throw new IllegalStateException("TrueType unitsPerEm 无效: " + parsedUnitsPerEm);
        }
        int locaFormat = s16(head.offset + 50, head.offset + head.length);
        if (locaFormat != 0 && locaFormat != 1) {
            throw new IllegalStateException("TrueType loca 格式无效: " + locaFormat);
        }
        int parsedNumGlyphs = u16(maxp.offset + 4, maxp.offset + maxp.length);
        if (parsedNumGlyphs <= 0) {
            throw new IllegalStateException("TrueType 字形数量无效: " + parsedNumGlyphs);
        }
        int parsedNumberOfHMetrics = u16(hhea.offset + 34, hhea.offset + hhea.length);
        if (parsedNumberOfHMetrics <= 0 || parsedNumberOfHMetrics > parsedNumGlyphs) {
            throw new IllegalStateException("TrueType hhea 度量数量无效: " + parsedNumberOfHMetrics);
        }
        long hmtxNeeded = (long) parsedNumberOfHMetrics * 4L
                + (long) (parsedNumGlyphs - parsedNumberOfHMetrics) * 2L;
        if (hmtx.length < hmtxNeeded) {
            throw new IllegalStateException("TrueType hmtx 表长度不足");
        }

        this.unitsPerEm = parsedUnitsPerEm;
        this.numGlyphs = parsedNumGlyphs;
        this.numberOfHMetrics = parsedNumberOfHMetrics;
        this.hmtxOffset = hmtx.offset;
        this.glyphOffsets = parseLoca(loca, locaFormat, glyf);
        this.cmap = parseCmap(cmapTable);
    }

    /**
     * 按资源名获取解析后的字体 (失败结果不缓存).
     *
     * @param resourceName 相对 {@code /com/himamis/retex/renderer/javafx/} 的 TTF 资源路径
     * @return 解析后的字体
     */
    static GfvTrueTypeFont forResource(String resourceName) {
        if (resourceName == null || resourceName.isEmpty()) {
            throw new IllegalArgumentException("TrueType 字体资源名为空");
        }
        if (resourceName.charAt(0) == '/' || resourceName.contains("..")) {
            throw new IllegalArgumentException("TrueType 字体资源名非法: " + resourceName);
        }
        GfvTrueTypeFont cached = FONT_CACHE.get(resourceName);
        if (cached != null) {
            return cached;
        }
        byte[] bytes = readResource(resourceName);
        GfvTrueTypeFont parsed = new GfvTrueTypeFont(bytes);
        GfvTrueTypeFont existing = FONT_CACHE.putIfAbsent(resourceName, parsed);
        return existing != null ? existing : parsed;
    }

    /**
     * 直接解析 TTF 字节, 供测试与资源加载复用.
     *
     * @param data TTF 字节
     * @return 解析后的字体
     */
    static GfvTrueTypeFont parse(byte[] data) {
        return new GfvTrueTypeFont(data);
    }

    // 从 classpath 读取 TTF 字节
    private static byte[] readResource(String resourceName) {
        try (InputStream input = GfvTrueTypeFont.class.getResourceAsStream(RESOURCE_ROOT + resourceName)) {
            if (input == null) {
                throw new IllegalStateException("找不到 TrueType 字体资源: " + resourceName);
            }
            return input.readAllBytes();
        } catch (IOException error) {
            throw new IllegalStateException("读取 TrueType 字体资源失败: " + resourceName, error);
        }
    }

    /**
     * @return 每 em 的字体单位数
     */
    int getUnitsPerEm() {
        return unitsPerEm;
    }

    /**
     * @return 字形总数
     */
    int getNumGlyphs() {
        return numGlyphs;
    }

    /**
     * 把 Unicode 码点映射为字形编号.
     *
     * @param codePoint Unicode 码点
     * @return 字形编号, 缺失或映射到 .notdef 时返回 0
     */
    int glyphIndex(int codePoint) {
        if (codePoint < 0 || codePoint > Character.MAX_CODE_POINT) {
            return 0;
        }
        int glyphId = cmap.lookup(data, codePoint);
        return glyphId > 0 && glyphId < numGlyphs ? glyphId : 0;
    }

    /**
     * 获取字形轮廓与前进宽度.
     *
     * @param glyphId 字形编号
     * @return 字形数据
     */
    Glyph getGlyph(int glyphId) {
        if (glyphId < 0 || glyphId >= numGlyphs) {
            throw new IllegalStateException("TrueType 字形编号越界: " + glyphId);
        }
        return getOrBuildGlyph(glyphId, new HashSet<>(), 0);
    }

    // 解析 TTF 表目录
    private Map<String, TableRecord> parseTableDirectory() {
        int limit = data.length;
        int numTables = u16(4, limit);
        if (numTables <= 0 || 12L + (long) numTables * 16L > limit) {
            throw new IllegalStateException("TrueType 表目录长度无效: " + numTables);
        }
        Map<String, TableRecord> tables = new HashMap<>();
        for (int i = 0; i < numTables; i++) {
            int recordOffset = 12 + i * 16;
            String tag = readTag(recordOffset, limit);
            long offsetLong = u32(recordOffset + 8, limit);
            long lengthLong = u32(recordOffset + 12, limit);
            if (offsetLong > limit || lengthLong > limit - offsetLong) {
                throw new IllegalStateException("TrueType 表记录越界: " + tag);
            }
            tables.put(tag, new TableRecord((int) offsetLong, (int) lengthLong));
        }
        return tables;
    }

    // 读取 4 字节表标签
    private String readTag(int offset, int limit) {
        if (offset < 0 || offset + 4 > limit) {
            throw new IllegalStateException("TrueType 表标签越界");
        }
        StringBuilder sb = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            sb.append((char) (data[offset + i] & 0xFF));
        }
        return sb.toString();
    }

    // 获取必需表并校验最小长度
    private static TableRecord requireTable(
            Map<String, TableRecord> tables, String tag, int minLength) {
        TableRecord record = tables.get(tag);
        if (record == null) {
            throw new IllegalStateException("TrueType 缺少必需表: " + tag);
        }
        if (record.length < minLength) {
            throw new IllegalStateException("TrueType 表长度不足: " + tag);
        }
        return record;
    }

    // 解析 loca 表并转换为字形数据绝对偏移
    private int[] parseLoca(TableRecord loca, int locaFormat, TableRecord glyf) {
        int entries = numGlyphs + 1;
        long needed = (long) entries * (locaFormat == 0 ? 2L : 4L);
        if (loca.length < needed) {
            throw new IllegalStateException("TrueType loca 表长度不足");
        }
        int[] offsets = new int[entries];
        long previous = 0;
        int locaLimit = loca.offset + loca.length;
        for (int i = 0; i < entries; i++) {
            long raw = locaFormat == 0
                    ? (long) u16(loca.offset + i * 2, locaLimit) * 2L
                    : u32(loca.offset + i * 4, locaLimit);
            if (raw < previous || raw > glyf.length) {
                throw new IllegalStateException("TrueType loca 偏移无效: " + raw);
            }
            previous = raw;
            offsets[i] = glyf.offset + (int) raw;
        }
        return offsets;
    }

    // 解析 cmap 表并选择 Unicode 覆盖最好的子表
    private Cmap parseCmap(TableRecord cmapTable) {
        int cmapStart = cmapTable.offset;
        int cmapEnd = cmapTable.offset + cmapTable.length;
        int numSubtables = u16(cmapStart + 2, cmapEnd);
        if (numSubtables <= 0 || 4L + (long) numSubtables * 8L > cmapTable.length) {
            throw new IllegalStateException("TrueType cmap 子表数量无效: " + numSubtables);
        }
        Cmap best = null;
        int bestScore = Integer.MIN_VALUE;
        RuntimeException lastError = null;
        for (int i = 0; i < numSubtables; i++) {
            int recordOffset = cmapStart + 4 + i * 8;
            int platformId = u16(recordOffset, cmapEnd);
            int encodingId = u16(recordOffset + 2, cmapEnd);
            long subOffsetLong = u32(recordOffset + 4, cmapEnd);
            if (subOffsetLong < 0 || subOffsetLong + 2 > cmapTable.length) {
                throw new IllegalStateException("TrueType cmap 子表偏移越界");
            }
            int subStart = cmapStart + (int) subOffsetLong;
            int format = u16(subStart, cmapEnd);
            int score = cmapScore(platformId, encodingId, format);
            if (score < 0 || score <= bestScore) {
                continue;
            }
            try {
                Cmap candidate = format == 12
                        ? parseCmapFormat12(subStart, cmapEnd)
                        : parseCmapFormat4(subStart, cmapEnd);
                if (candidate != null) {
                    best = candidate;
                    bestScore = score;
                }
            } catch (RuntimeException error) {
                // 当前子表损坏时保留错误, 若后续没有可用子表再整体失败
                lastError = error;
            }
        }
        if (best == null) {
            if (lastError != null) {
                throw lastError;
            }
            throw new IllegalStateException("TrueType 字体缺少可用的 Unicode cmap 子表");
        }
        return best;
    }

    // 计算 cmap 子表优先级
    private static int cmapScore(int platformId, int encodingId, int format) {
        if (format == 12) {
            if (platformId == 3 && encodingId == 10) {
                return 60;
            }
            if (platformId == 0) {
                return 50;
            }
            return 40;
        }
        if (format == 4) {
            if (platformId == 3 && encodingId == 1) {
                return 30;
            }
            if (platformId == 0) {
                return 20;
            }
            return 10;
        }
        return -1;
    }

    // 解析 cmap format 12 子表
    private Cmap parseCmapFormat12(int subStart, int cmapEnd) {
        long lengthLong = u32(subStart + 4, cmapEnd);
        if (lengthLong < 16 || subStart + lengthLong > cmapEnd) {
            throw new IllegalStateException("TrueType cmap format 12 长度无效");
        }
        int subEnd = subStart + (int) lengthLong;
        long numGroupsLong = u32(subStart + 12, subEnd);
        if (numGroupsLong > 100000L || 16L + numGroupsLong * 12L > lengthLong) {
            throw new IllegalStateException("TrueType cmap format 12 分组数量无效");
        }
        int numGroups = (int) numGroupsLong;
        int[] starts = new int[numGroups];
        int[] ends = new int[numGroups];
        int[] glyphIds = new int[numGroups];
        for (int i = 0; i < numGroups; i++) {
            int groupOffset = subStart + 16 + i * 12;
            long startChar = u32(groupOffset, subEnd);
            long endChar = u32(groupOffset + 4, subEnd);
            long startGlyph = u32(groupOffset + 8, subEnd);
            if (startChar > endChar || endChar > Character.MAX_CODE_POINT
                    || startGlyph > 0xFFFFL || startGlyph + (endChar - startChar) > 0xFFFFL) {
                throw new IllegalStateException("TrueType cmap format 12 分组越界");
            }
            starts[i] = (int) startChar;
            ends[i] = (int) endChar;
            glyphIds[i] = (int) startGlyph;
        }
        return new CmapFormat12(starts, ends, glyphIds);
    }

    // 解析 cmap format 4 子表
    private Cmap parseCmapFormat4(int subStart, int cmapEnd) {
        int length = u16(subStart + 2, cmapEnd);
        if (length < 16 || subStart + length > cmapEnd) {
            throw new IllegalStateException("TrueType cmap format 4 长度无效");
        }
        int subEnd = subStart + length;
        int segCountX2 = u16(subStart + 6, subEnd);
        if (segCountX2 < 2 || (segCountX2 & 1) != 0) {
            throw new IllegalStateException("TrueType cmap format 4 段数量无效");
        }
        int segCount = segCountX2 / 2;
        int endCodesStart = subStart + 14;
        int startCodesStart = endCodesStart + segCount * 2 + 2;
        int deltasStart = startCodesStart + segCount * 2;
        int rangeOffsetsStart = deltasStart + segCount * 2;
        int glyphArrayStart = rangeOffsetsStart + segCount * 2;
        if (glyphArrayStart > subEnd) {
            throw new IllegalStateException("TrueType cmap format 4 数组越界");
        }
        int[] endCodes = new int[segCount];
        int[] startCodes = new int[segCount];
        int[] deltas = new int[segCount];
        int[] rangeOffsets = new int[segCount];
        for (int i = 0; i < segCount; i++) {
            endCodes[i] = u16(endCodesStart + i * 2, subEnd);
            startCodes[i] = u16(startCodesStart + i * 2, subEnd);
            deltas[i] = s16(deltasStart + i * 2, subEnd);
            rangeOffsets[i] = u16(rangeOffsetsStart + i * 2, subEnd);
            if (startCodes[i] > endCodes[i]) {
                throw new IllegalStateException("TrueType cmap format 4 段范围无效");
            }
        }
        return new CmapFormat4(
                endCodes, startCodes, deltas, rangeOffsets, rangeOffsetsStart, subEnd);
    }

    // 获取或递归构建字形
    private Glyph getOrBuildGlyph(int glyphId, Set<Integer> visiting, int depth) {
        Glyph cached = glyphCache.get(glyphId);
        if (cached != null) {
            return cached;
        }
        if (depth > MAX_COMPOSITE_DEPTH) {
            throw new IllegalStateException("TrueType 复合字形嵌套过深: " + glyphId);
        }
        if (!visiting.add(glyphId)) {
            throw new IllegalStateException("TrueType 复合字形存在循环引用: " + glyphId);
        }
        try {
            Glyph built = parseGlyph(glyphId, visiting, depth);
            Glyph existing = glyphCache.putIfAbsent(glyphId, built);
            return existing != null ? existing : built;
        } finally {
            visiting.remove(glyphId);
        }
    }

    // 解析单个字形 (简单或复合)
    private Glyph parseGlyph(int glyphId, Set<Integer> visiting, int depth) {
        int start = glyphOffsets[glyphId];
        int end = glyphOffsets[glyphId + 1];
        double advanceWidth = readAdvanceWidth(glyphId);
        if (start == end) {
            return new Glyph(new GGeneralPathFx(GPathIterator.WIND_NON_ZERO), advanceWidth, false);
        }
        if (end - start < 10) {
            throw new IllegalStateException("TrueType 字形数据过短: " + glyphId);
        }
        int numberOfContours = s16(start, end);
        if (numberOfContours == 0) {
            return new Glyph(new GGeneralPathFx(GPathIterator.WIND_NON_ZERO), advanceWidth, false);
        }
        if (numberOfContours > 0) {
            return parseSimpleGlyph(start, end, numberOfContours, advanceWidth);
        }
        return parseCompositeGlyph(start, end, advanceWidth, visiting, depth);
    }

    // 读取字符前进宽度 (font units)
    private double readAdvanceWidth(int glyphId) {
        int metricIndex = Math.min(glyphId, numberOfHMetrics - 1);
        return u16(hmtxOffset + metricIndex * 4, hmtxOffset + (numberOfHMetrics - 1) * 4 + 4);
    }

    // 解析简单字形轮廓
    private Glyph parseSimpleGlyph(int start, int end, int numberOfContours, double advanceWidth) {
        int position = start + 10;
        long endPointsBytes = (long) numberOfContours * 2L;
        if (position + endPointsBytes + 2L > end) {
            throw new IllegalStateException("TrueType 简单字形端点数组越界");
        }
        int[] endPoints = new int[numberOfContours];
        int previousEnd = -1;
        for (int i = 0; i < numberOfContours; i++) {
            endPoints[i] = u16(position + i * 2, end);
            if (endPoints[i] < previousEnd) {
                throw new IllegalStateException("TrueType 简单字形轮廓端点乱序");
            }
            previousEnd = endPoints[i];
        }
        position += numberOfContours * 2;
        int instructionLength = u16(position, end);
        position += 2;
        if (position + instructionLength > end) {
            throw new IllegalStateException("TrueType 简单字形指令越界");
        }
        position += instructionLength;

        int pointCount = endPoints[numberOfContours - 1] + 1;
        if (pointCount <= 0 || pointCount > MAX_POINTS) {
            throw new IllegalStateException("TrueType 简单字形点数无效: " + pointCount);
        }
        int[] flags = new int[pointCount];
        int pointIndex = 0;
        while (pointIndex < pointCount) {
            int flag = u8(position, end);
            position++;
            flags[pointIndex++] = flag;
            if ((flag & POINT_REPEAT) != 0) {
                int repeat = u8(position, end);
                position++;
                if (pointIndex + repeat > pointCount) {
                    throw new IllegalStateException("TrueType 简单字形重复标志越界");
                }
                for (int r = 0; r < repeat; r++) {
                    flags[pointIndex++] = flag;
                }
            }
        }
        int[] xs = new int[pointCount];
        int[] ys = new int[pointCount];
        int coordinate = 0;
        for (int i = 0; i < pointCount; i++) {
            int flag = flags[i];
            if ((flag & POINT_X_SHORT) != 0) {
                int delta = u8(position, end);
                position++;
                coordinate += (flag & POINT_X_SAME_OR_POSITIVE) != 0 ? delta : -delta;
            } else if ((flag & POINT_X_SAME_OR_POSITIVE) == 0) {
                coordinate += s16(position, end);
                position += 2;
            }
            xs[i] = coordinate;
        }
        coordinate = 0;
        for (int i = 0; i < pointCount; i++) {
            int flag = flags[i];
            if ((flag & POINT_Y_SHORT) != 0) {
                int delta = u8(position, end);
                position++;
                coordinate += (flag & POINT_Y_SAME_OR_POSITIVE) != 0 ? delta : -delta;
            } else if ((flag & POINT_Y_SAME_OR_POSITIVE) == 0) {
                coordinate += s16(position, end);
                position += 2;
            }
            ys[i] = coordinate;
        }

        GGeneralPathFx path = new GGeneralPathFx(GPathIterator.WIND_NON_ZERO);
        int contourStart = 0;
        boolean hasOutline = false;
        for (int contour = 0; contour < numberOfContours; contour++) {
            int contourEnd = endPoints[contour];
            int contourSize = contourEnd - contourStart + 1;
            if (contourSize > 0) {
                appendContour(path, xs, ys, flags, contourStart, contourSize);
                hasOutline = true;
            }
            contourStart = contourEnd + 1;
        }
        return new Glyph(path, advanceWidth, hasOutline);
    }

    // 把单个 TrueType 轮廓点序列转换为二次贝塞尔路径
    private static void appendContour(
            GGeneralPathFx path, int[] xs, int[] ys, int[] flags, int first, int count) {
        int onCurveIndex = -1;
        for (int i = 0; i < count; i++) {
            if ((flags[first + i] & POINT_ON_CURVE) != 0) {
                onCurveIndex = i;
                break;
            }
        }
        if (onCurveIndex >= 0) {
            appendContourWithOnCurve(path, xs, ys, flags, first, count, onCurveIndex);
        } else {
            appendAllOffCurveContour(path, xs, ys, first, count);
        }
    }

    // 处理至少包含一个曲线点的轮廓, 以该曲线点作为起点
    private static void appendContourWithOnCurve(
            GGeneralPathFx path, int[] xs, int[] ys, int[] flags,
            int first, int count, int startIndex) {
        double startX = xs[first + startIndex];
        double startY = ys[first + startIndex];
        path.moveTo(startX, startY);
        double controlX = 0;
        double controlY = 0;
        boolean haveControl = false;
        for (int step = 1; step <= count; step++) {
            int index = (startIndex + step) % count;
            double pointX = xs[first + index];
            double pointY = ys[first + index];
            boolean onCurve = (flags[first + index] & POINT_ON_CURVE) != 0;
            if (onCurve) {
                if (haveControl) {
                    path.quadTo(controlX, controlY, pointX, pointY);
                    haveControl = false;
                } else {
                    path.lineTo(pointX, pointY);
                }
            } else {
                if (haveControl) {
                    double midX = (controlX + pointX) / 2.0;
                    double midY = (controlY + pointY) / 2.0;
                    path.quadTo(controlX, controlY, midX, midY);
                }
                controlX = pointX;
                controlY = pointY;
                haveControl = true;
            }
        }
        path.closePath();
    }

    // 处理全部为离曲线点的轮廓, 隐含起点为首尾点的中点
    private static void appendAllOffCurveContour(
            GGeneralPathFx path, int[] xs, int[] ys, int first, int count) {
        double startX = (xs[first + count - 1] + xs[first]) / 2.0;
        double startY = (ys[first + count - 1] + ys[first]) / 2.0;
        path.moveTo(startX, startY);
        double controlX = 0;
        double controlY = 0;
        boolean haveControl = false;
        for (int i = 0; i < count; i++) {
            double pointX = xs[first + i];
            double pointY = ys[first + i];
            if (haveControl) {
                double midX = (controlX + pointX) / 2.0;
                double midY = (controlY + pointY) / 2.0;
                path.quadTo(controlX, controlY, midX, midY);
            }
            controlX = pointX;
            controlY = pointY;
            haveControl = true;
        }
        path.quadTo(controlX, controlY, startX, startY);
        path.closePath();
    }

    // 解析复合字形, 合并各组件变换后的轮廓
    private Glyph parseCompositeGlyph(
            int start, int end, double advanceWidth, Set<Integer> visiting, int depth) {
        GGeneralPathFx path = new GGeneralPathFx(GPathIterator.WIND_NON_ZERO);
        FontPathSink sink = new FontPathSink(path);
        boolean hasOutline = false;
        boolean haveInstructions = false;
        boolean moreComponents = true;
        int componentCount = 0;
        int position = start + 10;
        while (moreComponents) {
            if (++componentCount > MAX_COMPONENTS) {
                throw new IllegalStateException("TrueType 复合字形组件数量过多");
            }
            if (position + 4L > end) {
                throw new IllegalStateException("TrueType 复合字形组件越界");
            }
            int flags = u16(position, end);
            int componentGlyphId = u16(position + 2, end);
            position += 4;
            if (componentGlyphId >= numGlyphs) {
                throw new IllegalStateException("TrueType 复合字形组件编号越界: " + componentGlyphId);
            }
            double dx;
            double dy;
            if ((flags & FLAG_ARGS_ARE_XY_VALUES) == 0) {
                throw new IllegalStateException("TrueType 复合字形不支持点索引匹配偏移");
            }
            if ((flags & FLAG_ARG_1_AND_2_ARE_WORDS) != 0) {
                if (position + 4L > end) {
                    throw new IllegalStateException("TrueType 复合字形参数越界");
                }
                dx = s16(position, end);
                dy = s16(position + 2, end);
                position += 4;
            } else {
                if (position + 2L > end) {
                    throw new IllegalStateException("TrueType 复合字形参数越界");
                }
                dx = s8(position, end);
                dy = s8(position + 1, end);
                position += 2;
            }
            double a = 1.0;
            double b = 0.0;
            double c = 0.0;
            double d = 1.0;
            if ((flags & FLAG_WE_HAVE_A_SCALE) != 0) {
                if (position + 2L > end) {
                    throw new IllegalStateException("TrueType 复合字形缩放参数越界");
                }
                a = f2Dot14(s16(position, end));
                d = a;
                position += 2;
            } else if ((flags & FLAG_WE_HAVE_AN_X_AND_Y_SCALE) != 0) {
                if (position + 4L > end) {
                    throw new IllegalStateException("TrueType 复合字形缩放参数越界");
                }
                a = f2Dot14(s16(position, end));
                d = f2Dot14(s16(position + 2, end));
                position += 4;
            } else if ((flags & FLAG_WE_HAVE_A_TWO_BY_TWO) != 0) {
                if (position + 8L > end) {
                    throw new IllegalStateException("TrueType 复合字形矩阵参数越界");
                }
                a = f2Dot14(s16(position, end));
                b = f2Dot14(s16(position + 2, end));
                c = f2Dot14(s16(position + 4, end));
                d = f2Dot14(s16(position + 6, end));
                position += 8;
            }
            boolean scaledOffset = (flags & FLAG_SCALED_COMPONENT_OFFSET) != 0;
            boolean unscaledOffset = (flags & FLAG_UNSCALED_COMPONENT_OFFSET) != 0;
            if (scaledOffset && unscaledOffset) {
                throw new IllegalStateException("TrueType 复合字形偏移缩放标志冲突");
            }
            double translateX = scaledOffset ? a * dx + c * dy : dx;
            double translateY = scaledOffset ? b * dx + d * dy : dy;
            if ((flags & FLAG_WE_HAVE_INSTRUCTIONS) != 0) {
                haveInstructions = true;
            }
            Glyph child = getOrBuildGlyph(componentGlyphId, visiting, depth + 1);
            if (child.hasOutline) {
                double[] matrix = {a, b, c, d, translateX, translateY};
                GfvVectorPath.emit(child.path, matrix, sink);
                hasOutline = true;
            }
            moreComponents = (flags & FLAG_MORE_COMPONENTS) != 0;
        }
        if (haveInstructions) {
            if (position + 2L > end) {
                throw new IllegalStateException("TrueType 复合字形指令长度越界");
            }
            int instructionLength = u16(position, end);
            position += 2;
            if (position + instructionLength > end) {
                throw new IllegalStateException("TrueType 复合字形指令数据越界");
            }
        }
        return new Glyph(path, advanceWidth, hasOutline);
    }

    // 把 16 位有符号数解析为 F2Dot14 定点小数
    private static double f2Dot14(int value) {
        return value / 16384.0;
    }

    // 读取无符号单字节
    private int u8(int position, int limit) {
        if (position < 0 || position + 1 > limit || position + 1 > data.length) {
            throw new IllegalStateException("TrueType 数据越界: " + position);
        }
        return data[position] & 0xFF;
    }

    // 读取有符号单字节
    private int s8(int position, int limit) {
        return (byte) u8(position, limit);
    }

    // 读取大端无符号双字节
    private int u16(int position, int limit) {
        if (position < 0 || position + 2 > limit || position + 2 > data.length) {
            throw new IllegalStateException("TrueType 数据越界: " + position);
        }
        return ((data[position] & 0xFF) << 8) | (data[position + 1] & 0xFF);
    }

    // 读取大端有符号双字节
    private int s16(int position, int limit) {
        return (short) u16(position, limit);
    }

    // 读取大端无符号四字节
    private long u32(int position, int limit) {
        if (position < 0 || position + 4 > limit || position + 4 > data.length) {
            throw new IllegalStateException("TrueType 数据越界: " + position);
        }
        return ((long) (data[position] & 0xFF) << 24)
                | ((long) (data[position + 1] & 0xFF) << 16)
                | ((long) (data[position + 2] & 0xFF) << 8)
                | (long) (data[position + 3] & 0xFF);
    }

    /**
     * TTF 表记录: 偏移与长度.
     */
    private static final class TableRecord {

        // 表在文件中的起始偏移
        private final int offset;
        // 表字节长度
        private final int length;

        TableRecord(int offset, int length) {
            this.offset = offset;
            this.length = length;
        }
    }

    /**
     * 解析后的字形: 字体单位轮廓与水平前进宽度.
     */
    static final class Glyph {

        // 字体单位下的轮廓路径, winding rule 为 WIND_NON_ZERO
        private final GGeneralPathFx path;
        // 字体单位下的水平前进宽度
        private final double advanceWidth;
        // 是否包含有效轮廓段
        private final boolean hasOutline;

        Glyph(GGeneralPathFx path, double advanceWidth, boolean hasOutline) {
            this.path = path;
            this.advanceWidth = advanceWidth;
            this.hasOutline = hasOutline;
        }

        /**
         * @return 字体单位下轮廓路径
         */
        GGeneralPathFx getPath() {
            return path;
        }

        /**
         * @return 字体单位下水平前进宽度
         */
        double getAdvanceWidth() {
            return advanceWidth;
        }

        /**
         * @return 是否存在可见轮廓 (空白字符如空格为 false)
         */
        boolean hasOutline() {
            return hasOutline;
        }
    }

    /**
     * Unicode 码点到字形编号的映射表.
     */
    private interface Cmap {

        // 查找码点对应的字形编号, 缺失返回 0
        int lookup(byte[] data, int codePoint);
    }

    /**
     * cmap format 12 映射.
     */
    private static final class CmapFormat12 implements Cmap {

        // 分组起始码点
        private final int[] starts;
        // 分组结束码点
        private final int[] ends;
        // 分组起始字形编号
        private final int[] glyphIds;

        CmapFormat12(int[] starts, int[] ends, int[] glyphIds) {
            this.starts = starts;
            this.ends = ends;
            this.glyphIds = glyphIds;
        }

        @Override
        public int lookup(byte[] data, int codePoint) {
            for (int i = 0; i < starts.length; i++) {
                if (codePoint >= starts[i] && codePoint <= ends[i]) {
                    return glyphIds[i] + (codePoint - starts[i]);
                }
            }
            return 0;
        }
    }

    /**
     * cmap format 4 映射 (BMP 码点).
     */
    private static final class CmapFormat4 implements Cmap {

        // 各段结束码点
        private final int[] endCodes;
        // 各段起始码点
        private final int[] startCodes;
        // 各段 idDelta
        private final int[] idDeltas;
        // 各段 idRangeOffset
        private final int[] idRangeOffsets;
        // idRangeOffset 数组的起始偏移
        private final int idRangeOffsetStart;
        // 子表结束偏移
        private final int limit;

        CmapFormat4(
                int[] endCodes, int[] startCodes, int[] idDeltas, int[] idRangeOffsets,
                int idRangeOffsetStart, int limit) {
            this.endCodes = endCodes;
            this.startCodes = startCodes;
            this.idDeltas = idDeltas;
            this.idRangeOffsets = idRangeOffsets;
            this.idRangeOffsetStart = idRangeOffsetStart;
            this.limit = limit;
        }

        @Override
        public int lookup(byte[] data, int codePoint) {
            if (codePoint < 0 || codePoint > 0xFFFF) {
                return 0;
            }
            for (int i = 0; i < endCodes.length; i++) {
                if (codePoint > endCodes[i]) {
                    continue;
                }
                if (codePoint < startCodes[i]) {
                    return 0;
                }
                int delta = idDeltas[i];
                int rangeOffset = idRangeOffsets[i];
                if (rangeOffset == 0) {
                    return (codePoint + delta) & 0xFFFF;
                }
                int glyphOffset = idRangeOffsetStart + i * 2 + rangeOffset
                        + (codePoint - startCodes[i]) * 2;
                if (glyphOffset < 0 || glyphOffset + 2 > limit
                        || glyphOffset + 2 > data.length) {
                    throw new IllegalStateException("TrueType cmap format 4 查找越界");
                }
                int glyphId = ((data[glyphOffset] & 0xFF) << 8)
                        | (data[glyphOffset + 1] & 0xFF);
                if (glyphId == 0) {
                    return 0;
                }
                return (glyphId + delta) & 0xFFFF;
            }
            return 0;
        }
    }

    /**
     * 把字体单位路径经变换写入目标路径的接收器.
     */
    private static final class FontPathSink implements GfvVectorPath.Sink {

        // 目标路径
        private final GGeneralPathFx target;

        FontPathSink(GGeneralPathFx target) {
            this.target = target;
        }

        @Override
        public void moveTo(double x, double y) {
            target.moveTo(x, y);
        }

        @Override
        public void lineTo(double x, double y) {
            target.lineTo(x, y);
        }

        @Override
        public void quadTo(double x1, double y1, double x, double y) {
            target.quadTo(x1, y1, x, y);
        }

        @Override
        public void cubicTo(double x1, double y1, double x2, double y2, double x, double y) {
            target.curveTo(x1, y1, x2, y2, x, y);
        }

        @Override
        public void closePath() {
            target.closePath();
        }
    }
}
