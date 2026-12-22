package com.bingbaihanji.gfv.plugin.fixture;

import com.bingbaihanji.gfv.plugin.api.GfvHostApi;
import com.bingbaihanji.gfv.plugin.api.GfvViewExtension;
import com.bingbaihanji.gfv.plugin.api.GfvViewPresentation;
import com.bingbaihanji.sunsen.api.annotation.Extension;

import javafx.scene.Node;
import javafx.scene.control.Label;

/**
 * 测试用独立窗口视图扩展.
 */
@Extension(id = "fixture.window.view", description = "测试窗口视图")
public class FixtureWindowViewExtension implements GfvViewExtension {

    @Override
    public String getViewId() {
        return "fixture.window.view.id";
    }

    @Override
    public String getViewTitle() {
        return "Fixture Window";
    }

    @Override
    public GfvViewPresentation getPresentation() {
        return GfvViewPresentation.WINDOW;
    }

    @Override
    public Node createView(GfvHostApi host) {
        return new Label("Fixture Window Content");
    }
}
