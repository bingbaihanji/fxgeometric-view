package com.bingbaihanji.gfv.gui.view;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.gui.view.probcalculator.Procedure;
import com.bingbaihanji.geo.common.gui.view.probcalculator.StatisticsCollection;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;

/**
 * 概率计算器设置 XML 写出工具单元测试.
 */
class GfvProbabilitySettingsXmlTest {

    @Test
    void writesDistributionIntervalAndStatisticsFromSettings() {
        AppCommon app = newApp();
        Construction cons = app.getKernel().getConstruction();
        ProbabilityCalculatorSettings settings = app.getSettings().getProbCalcSettings();
        settings.setDistributionType(Dist.BINOMIAL);
        settings.setParameters(new GeoNumeric[] {
                new GeoNumeric(cons, 20), new GeoNumeric(cons, 0.25)
        });
        settings.setCumulative(true);
        settings.setOverlayActive(true);
        settings.setProbInterval(0, new GeoNumeric(cons, 2), new GeoNumeric(cons, 5));
        StatisticsCollection stats = settings.getCollection();
        stats.setSelectedProcedure(Procedure.TMEAN_TEST);
        stats.mean = 0.5;
        stats.sd = 1.5;
        stats.n = 25;
        stats.count = 12;
        stats.level = 0.95;
        stats.setActive(true);
        settings.setCollection(stats);

        XMLStringBuilder sb = new XMLStringBuilder();
        GfvProbabilityCalculatorXml.write(sb, settings);
        String xml = sb.toString();

        assertTrue(xml.contains("<probabilityCalculator>"), "应写出 probabilityCalculator 根节点");
        assertTrue(xml.contains("<distribution"), "应写出 distribution 节点");
        assertTrue(xml.contains("type=\"" + Dist.BINOMIAL.ordinal() + "\""), "应写出分布类型序号");
        assertTrue(xml.contains("isCumulative=\"true\""), "应写出累计标志");
        assertTrue(xml.contains("isOverlayActive=\"true\""), "应写出叠加标志");
        assertTrue(xml.contains("parameters=\"20.0,0.25\""), "应写出分布参数");
        assertTrue(xml.contains("<interval"), "应写出 interval 节点");
        assertTrue(xml.contains("mode=\"0\""), "应写出概率模式");
        assertTrue(xml.contains("low=\"2\""), "应写出区间下界");
        assertTrue(xml.contains("high=\"5\""), "应写出区间上界");
        assertTrue(xml.contains("<statisticsCollection"), "应写出 statisticsCollection 节点");
        assertTrue(xml.contains("procedure=\"TMEAN_TEST\""), "应写出统计检验方法");
        assertTrue(xml.contains("mean=\"0.5\""), "应写出统计均值");
        assertTrue(xml.contains("n=\"25\""), "应写出样本量");
        assertTrue(xml.contains("active=\"true\""), "应写出统计子页激活状态");
        assertTrue(xml.contains("</probabilityCalculator>"), "应关闭 probabilityCalculator 根节点");

        XMLStringBuilder activeSb = new XMLStringBuilder();
        GfvProbabilityCalculatorXml.write(activeSb, settings, false);
        assertTrue(activeSb.toString().contains("active=\"false\""), "显式激活状态应覆盖集合标记");
    }

    @Test
    void handlesNullAndUnsetSettingsSafely() {
        XMLStringBuilder nullSettings = new XMLStringBuilder();
        assertDoesNotThrow(() -> GfvProbabilityCalculatorXml.write(nullSettings, null));
        assertDoesNotThrow(() -> GfvProbabilityCalculatorXml.write(null, null));
        assertTrue(nullSettings.isEmpty(), "空设置不应写出任何 XML");

        ProbabilityCalculatorSettings defaults = new ProbabilityCalculatorSettings();
        XMLStringBuilder unset = new XMLStringBuilder();
        assertDoesNotThrow(() -> GfvProbabilityCalculatorXml.write(unset, defaults));
        assertDoesNotThrow(() -> GfvProbabilityCalculatorXml.write(null, defaults));
        String xml = unset.toString();
        assertTrue(xml.contains("<probabilityCalculator>"), "未设置时应写出安全的默认结构");
        assertTrue(xml.contains("<distribution"), "未设置时应写出 distribution 节点");
        assertTrue(xml.contains("type=\"" + Dist.NORMAL.ordinal() + "\""), "默认分布应为正态分布");
        assertTrue(xml.contains("parameters=\"\""), "默认参数应为空字符串");
        assertTrue(xml.contains("<interval"), "未设置时应写出 interval 节点");
        assertTrue(xml.contains("low=\"0\""), "缺失下界应回退为 0");
        assertTrue(xml.contains("high=\"0\""), "缺失上界应回退为 0");
        assertTrue(xml.contains("<statisticsCollection"), "未设置统计集合应按默认格式写出");
    }

    // 创建无界面测试应用以构造 GeoNumeric 对象
    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
    }
}
