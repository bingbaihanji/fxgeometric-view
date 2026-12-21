package com.himamis.retex.renderer.javafx;

import java.util.logging.Level;
import java.util.logging.Logger;

import com.himamis.retex.renderer.javafx.font.FontFactoryJavaFx;
import com.himamis.retex.renderer.javafx.graphics.GraphicsFactoryJavaFx;
import com.himamis.retex.renderer.share.platform.FactoryProvider;
import com.himamis.retex.renderer.share.platform.font.FontFactory;
import com.himamis.retex.renderer.share.platform.graphics.GraphicsFactory;

/**
 * JavaFX 平台工厂提供器: 为 retex 提供 JavaFX 字体工厂与图形工厂.
 */
public class FactoryProviderJavaFx extends FactoryProvider {

    private static final Logger LOGGER = Logger.getLogger(FactoryProviderJavaFx.class.getName());

    @Override
    protected FontFactory createFontFactory() {
        return new FontFactoryJavaFx();
    }

    @Override
    protected GraphicsFactory createGraphicsFactory() {
        return new GraphicsFactoryJavaFx();
    }

    @Override
    public void debug(Object msg) {
        if (msg instanceof Throwable) {
            LOGGER.log(Level.FINE, "retex 调试异常", (Throwable) msg);
        } else {
            LOGGER.fine("retex: " + msg);
        }
    }
}
