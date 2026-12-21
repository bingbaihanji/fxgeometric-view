package com.bingbaihanji.geo.common.jre.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;

class GgbRoundTripTest {

    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
    }

    @Test
    void savesAndLoadsGgbArchive() throws Exception {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        kernel.getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("f(x)=x^2", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("c=Circle(A,B)", false);

        MyXMLioJre xmlio = (MyXMLioJre) app.createXMLio(kernel.getConstruction());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        xmlio.writeGeoGebraFile(out, false);
        byte[] ggb = out.toByteArray();

        List<String> entries = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(ggb))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.add(entry.getName());
            }
        }
        assertTrue(entries.contains("geogebra.xml"),
                "zip 中应包含 geogebra.xml，实际条目: " + entries);

        AppCommon loaded = newApp();
        Kernel loadedKernel = loaded.getKernel();
        MyXMLioJre loadedIo = (MyXMLioJre) loaded.createXMLio(loadedKernel.getConstruction());
        loadedIo.readZipFromInputStream(new ByteArrayInputStream(ggb), false);

        GeoElement pointA = loadedKernel.lookupLabel("A");
        assertNotNull(pointA, "应还原点 A");
        assertTrue(pointA instanceof GeoPoint);
        assertEquals(1.0, ((GeoPoint) pointA).getInhomX(), 1e-9);
        assertEquals(2.0, ((GeoPoint) pointA).getInhomY(), 1e-9);

        GeoElement pointB = loadedKernel.lookupLabel("B");
        assertNotNull(pointB, "应还原点 B");
        assertEquals(3.0, ((GeoPoint) pointB).getInhomX(), 1e-9);
        assertEquals(4.0, ((GeoPoint) pointB).getInhomY(), 1e-9);

        assertNotNull(loadedKernel.lookupLabel("f"), "应还原函数 f");
        assertNotNull(loadedKernel.lookupLabel("c"), "应还原圆 c");

        String xml = loaded.getXML();
        assertNotNull(xml);
        assertTrue(xml.contains("label=\"A\""), "导出的 XML 应包含对象标签 A");
        assertTrue(xml.contains("<geogebra"), "XML 应为 GeoGebra 格式");
    }
}
