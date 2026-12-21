package com.bingbaihanji.gfv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.net.URL;

import org.junit.jupiter.api.Test;

class GfvInfoTest {

    @Test
    void exposesApplicationMetadata() {
        assertEquals("GeoFunVis", GfvInfo.APP_NAME);
        assertEquals("GFV", GfvInfo.APP_SHORT_NAME);
        assertEquals("bingbaihanji", GfvInfo.AUTHOR);
        assertEquals("bingbaihanji@gmail.com", GfvInfo.EMAIL);
        assertNotNull(GfvInfo.VERSION);
        assertFalse(GfvInfo.VERSION.isEmpty());
    }

    @Test
    void logoResourceIsAvailableOnClasspath() {
        URL logo = GfvInfo.class.getResource(GfvInfo.LOGO_RESOURCE);
        assertNotNull(logo);
    }
}
