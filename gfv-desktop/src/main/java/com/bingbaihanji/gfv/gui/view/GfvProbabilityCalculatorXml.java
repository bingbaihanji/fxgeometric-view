package com.bingbaihanji.gfv.gui.view;

import com.bingbaihanji.geo.common.gui.view.probcalculator.StatisticsCollection;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist;

/**
 * 概率计算器设置 XML 写出工具.
 * <p>
 * 统一概率视图与未打开概率视图时从 {@link ProbabilityCalculatorSettings} 写出
 * {@code <probabilityCalculator>} 节点, 结构与公共 XML 读写器保持一致.
 */
public final class GfvProbabilityCalculatorXml {

    // 工具类禁止实例化
    private GfvProbabilityCalculatorXml() {
    }

    /**
     * 按设置写出概率计算器 XML, 统计子页是否激活沿用集合中的 active 标记.
     *
     * @param sb XML 构建器
     * @param settings 概率计算器设置, 为 null 时不写出
     */
    public static void write(XMLStringBuilder sb, ProbabilityCalculatorSettings settings) {
        write(sb, settings, null);
    }

    /**
     * 按设置写出概率计算器 XML, 可显式指定统计子页激活状态.
     *
     * @param sb XML 构建器
     * @param settings 概率计算器设置, 为 null 时不写出
     * @param statsActive 统计子页是否激活, 为 null 时保留集合中的 active 标记
     */
    public static void write(XMLStringBuilder sb, ProbabilityCalculatorSettings settings,
            Boolean statsActive) {
        if (sb == null || settings == null) {
            return;
        }
        Dist dist = settings.getDistributionType();
        if (dist == null) {
            dist = Dist.NORMAL;
        }
        sb.startOpeningTag("probabilityCalculator", 0).endTag();
        sb.startTag("distribution")
                .attr("type", dist.ordinal())
                .attr("isCumulative", settings.isCumulative())
                .attr("isOverlayActive", settings.isOverlayActive())
                .attr("parameters", buildParameters(settings.getParameters()))
                .endTag();
        sb.startTag("interval")
                .attr("mode", settings.getProbMode())
                .attr("low", numberValue(settings.getLow()))
                .attr("high", numberValue(settings.getHigh()))
                .endTag();
        StatisticsCollection collection = settings.getCollection();
        if (collection == null) {
            // 设置集合异常缺失时按默认集合写出, 保证 XML 结构完整
            collection = new StatisticsCollection();
        }
        if (statsActive != null) {
            collection.setActive(statsActive);
        }
        collection.getXML(sb);
        sb.closeTag("probabilityCalculator");
    }

    // 拼接逗号分隔的分布参数字符串
    private static String buildParameters(GeoNumeric[] parameters) {
        if (parameters == null || parameters.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parameters.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            GeoNumeric parameter = parameters[i];
            double value = parameter == null ? 0 : parameter.getDouble();
            if (!Double.isFinite(value)) {
                value = 0;
            }
            sb.append(Double.toString(value));
        }
        return sb.toString();
    }

    // 读取区间边界数值, 缺失或非有限值时回退为 0
    private static double numberValue(GeoNumberValue value) {
        if (value == null) {
            return 0;
        }
        double result = value.getDouble();
        return Double.isFinite(result) ? result : 0;
    }
}
