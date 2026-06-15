/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.Test;

public class CaseInsensitiveLinkedHashMapTest {

    @Test
    void testCreateMap() {
        Map<String, String> map = CaseInsensitiveLinkedHashMap.createMap();

        map.put("Key", "value");
        assertEquals("value", map.get("KEY"));
        assertEquals("value", map.get("key"));
        assertEquals("value", map.get("kEY"));

        assertTrue(map.containsKey("KEY"));
        assertTrue(map.containsKey("key"));

        assertNull(map.put(null, "nullValue"));
        assertNull(map.get(null));
        assertFalse(map.containsKey(null));
        assertNull(map.remove(null));

        assertEquals("value", map.remove("KEY"));
        assertFalse(map.containsKey("Key"));
    }

    @Test
    void testCopyOf() {
        Map<String, String> map = CaseInsensitiveLinkedHashMap.createMap();
        map.put("Test", "Data");

        Map<String, String> copy = CaseInsensitiveLinkedHashMap.copyOf(map);
        assertEquals("Data", copy.get("TEST"));
    }
}