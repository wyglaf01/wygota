package com.wygtv.tv;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.*;

public class HdhrTest {

    @Test public void readsFirmwareAndUpgradeFromDiscoverJson() throws Exception {
        Hdhr.Device d = Hdhr.parseDiscoverJson("{\"FriendlyName\":\"HDHomeRun FLEX 4K\",\"ModelNumber\":\"HDFX-4K\",\"DeviceID\":\"10ABCDEF\","
                + "\"FirmwareVersion\":\"20260326\",\"UpgradeAvailable\":\"20261201\",\"DeviceAuth\":\"abc\","
                + "\"BaseURL\":\"http://192.168.1.50\",\"LineupURL\":\"http://192.168.1.50/lineup.json\",\"TunerCount\":4}",
                "http://hdhomerun.local");
        assertEquals("20260326", d.firmwareVersion);
        assertEquals("20261201", d.upgradeAvailable);
        assertTrue(d.hasUpgrade());
        assertTrue(d.firmwareLine().contains("20260326"));
        assertTrue(d.firmwareLine().contains("20261201"));
        assertTrue(d.summary().contains("firmware"));
    }

    @Test public void currentFirmwareHasNoUpgradeField() throws Exception {
        Hdhr.Device d = Hdhr.parseDiscoverJson("{\"FriendlyName\":\"HDHomeRun\",\"DeviceID\":\"10ABCDEF\","
                + "\"FirmwareVersion\":\"20260326\",\"BaseURL\":\"http://192.168.1.50\","
                + "\"LineupURL\":\"http://192.168.1.50/lineup.json\",\"TunerCount\":2}",
                "http://hdhomerun.local");
        assertEquals("20260326", d.firmwareVersion);
        assertEquals("", d.upgradeAvailable);
        assertFalse(d.hasUpgrade());
        assertEquals("firmware 20260326", d.firmwareLine());
    }

    @Test public void applyFirmwareWritesPlaylistFields() throws Exception {
        Hdhr.Device d = Hdhr.parseDiscoverJson("{\"FriendlyName\":\"HDHomeRun\",\"DeviceID\":\"10ABCDEF\","
                + "\"FirmwareVersion\":\"20250101\",\"UpgradeAvailable\":\"20260202\",\"BaseURL\":\"http://1.2.3.4\","
                + "\"LineupURL\":\"http://1.2.3.4/lineup.json\",\"TunerCount\":2}", "http://1.2.3.4");
        JSONObject p = new JSONObject().put("title", "Antenna");
        Hdhr.applyFirmware(p, d);
        assertEquals("20250101", p.optString("firmware_version"));
        assertEquals("20260202", p.optString("upgrade_available"));
        assertTrue(Hdhr.playlistHasUpgrade(p));
        d.upgradeAvailable = "";
        Hdhr.applyFirmware(p, d);
        assertEquals("", p.optString("upgrade_available"));
        assertFalse(Hdhr.playlistHasUpgrade(p));
    }

    @Test(expected = IllegalStateException.class) public void recordEngineIsNotATuner() throws Exception {
        Hdhr.parseDiscoverJson("{\"FriendlyName\":\"RECORD\",\"StorageID\":\"x\",\"StorageURL\":\"http://1.2.3.4:59090/recorded_files.json\"}",
                "http://1.2.3.4:59090");
    }
}
