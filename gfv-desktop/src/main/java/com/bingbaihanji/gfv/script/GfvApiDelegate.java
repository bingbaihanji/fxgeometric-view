package com.bingbaihanji.gfv.script;

import java.io.File;
import java.io.IOException;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.jre.headless.ApiDelegate;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.export.GfvExportService;

/**
 * GgbAPI 平台委托：提供 PNG Base64 导出与打开本地文件。
 */
public final class GfvApiDelegate implements ApiDelegate {

    private final GfvApp app;

    public GfvApiDelegate(GfvApp app) {
        this.app = app;
    }

    @Override
    public String base64encodePNG(boolean transparent, double dpi, double exportScale,
            EuclidianView ev) {
        try {
            EuclidianViewFx view = ev instanceof EuclidianViewFx fx
                    ? fx : (EuclidianViewFx) app.getEuclidianView1();
            return GfvExportService.pngBase64(view, exportScale <= 0 ? 1 : exportScale, transparent);
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
            return "";
        }
    }

    @Override
    public void openFile(String strURL) {
        if (strURL == null) {
            return;
        }
        try {
            String path = strURL.startsWith("file:") ? new File(java.net.URI.create(strURL)).getPath()
                    : strURL;
            File file = new File(path);
            if (file.exists() && app.getGfvGuiManager() != null) {
                app.getGfvGuiManager().loadFile(file, false);
            }
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }
}
