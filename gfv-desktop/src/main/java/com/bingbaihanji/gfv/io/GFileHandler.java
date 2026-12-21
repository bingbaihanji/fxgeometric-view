package com.bingbaihanji.gfv.io;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.bingbaihanji.geo.common.io.XMLParseException;
import com.bingbaihanji.geo.common.jre.io.MyXMLioJre;
import com.bingbaihanji.geo.common.jre.util.Base64;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * 构造文件（.ggb/.ggt）加载流程（移植自 GeoGebra desktop/headless/GFileHandler）。
 */
public final class GFileHandler {

    private GFileHandler() {
    }

    /**
     * @param app 应用
     * @param is 输入流
     * @param isMacroFile 是否为宏文件
     * @return 是否成功加载
     * @throws XMLParseException XML 解析失败
     * @throws IOException 输入流读取失败
     */
    public static boolean loadXML(App app, InputStream is, boolean isMacroFile)
            throws XMLParseException, IOException {
        try {
            if (!isMacroFile) {
                app.setMoveMode();
            }

            // 确保对象显示在正确的视图
            app.setActiveView(App.VIEW_EUCLIDIAN);

            // 重置方程行为为应用默认值（清理此前文件应用的覆盖）
            app.getKernel().setEquationBehaviour(app.getConfig().getEquationBehaviour());

            // 重置唯一 id（针对旧文件）
            app.resetUniqueId();

            BufferedInputStream bis = new BufferedInputStream(is);

            if (bis.markSupported()) {
                bis.mark(Integer.MAX_VALUE);
                BufferedReader reader =
                        new BufferedReader(new InputStreamReader(bis, StandardCharsets.UTF_8));
                String str = reader.readLine();

                // 检查是否为 4.2 Chrome App 导出的 base64 编码 zip
                if (str != null && str.startsWith("UEs")) {
                    StringBuilder sb = new StringBuilder(str);
                    sb.append('\n');
                    while ((str = reader.readLine()) != null) {
                        sb.append(str).append('\n');
                    }
                    reader.close();
                    is.close();
                    bis.close();

                    byte[] zipFile = Base64.decode(sb.toString());
                    return app.loadXML(zipFile);
                }

                bis.reset();
            }

            ((MyXMLioJre) app.getXMLio()).readZipFromInputStream(bis, isMacroFile);

            is.close();
            bis.close();

            if (!isMacroFile) {
                app.getKernel().initUndoInfo();
                app.setSaved();
                app.resetCurrentFile();
            }

            // 宏可能改变命令字典
            app.updateCommandDictionary();
            return true;
        } catch (MyError err) {
            app.resetCurrentFile();
            app.showError(err);
            return false;
        }
    }
}
