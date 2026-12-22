package com.bingbaihanji.gfv.plugin.fixture;

import com.bingbaihanji.gfv.plugin.api.GfvHostApi;
import com.bingbaihanji.gfv.plugin.api.GfvViewExtension;
import com.bingbaihanji.gfv.plugin.api.GfvViewPresentation;
import com.bingbaihanji.sunsen.api.annotation.Extension;

import javafx.scene.Node;
import javafx.scene.control.Label;

/**
 * 测试用扩展视图, 返回简单 JavaFX 标签节点.
 */
@Extension(id = "fixture.view", description = "测试扩展视图")
public class FixtureViewExtension implements GfvViewExtension {

    @Override
    public String getViewId() {
        return "fixture.view.id";
    }

    @Override
    public String getViewTitle() {
        return "Fixture View";
    }

    @Override
    public GfvViewPresentation getPresentation() {
        return GfvViewPresentation.EXTRA_TAB;
    }

    @Override
    public Node createView(GfvHostApi host) {
        return new Label("Fixture View Content");
    }
}
