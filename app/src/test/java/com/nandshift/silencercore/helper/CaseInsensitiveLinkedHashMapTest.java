/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

public class CaseInsensitiveLinkedHashMapTest {

    @Test
    void testConstructorAndBasicOperations() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();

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
    void testCopyConstructor() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();
        map.put("Test", "Data");

        Map<String, String> copy = new CaseInsensitiveLinkedHashMap<>(map);
        assertEquals("Data", copy.get("TEST"));

        Map<String, String> nullCopy = new CaseInsensitiveLinkedHashMap<>(null);
        assertTrue(nullCopy.isEmpty());
    }

    @Test
    void testPutAll() {
        Map<String, String> input = new HashMap<>();
        input.put("K1", "V1");
        input.put("k2", "V2");
        input.put("KEY3", "V3");

        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();
        map.putAll(input);
        assertEquals("V1", map.get("k1"));
        assertEquals("V2", map.get("K2"));
        assertEquals("V3", map.get("key3"));
        assertEquals(3, map.size());
    }

    @Test
    void testKeySetAndValuesOrder() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();
        map.put("First", "1");
        map.put("Second", "2");

        Set<String> keys = map.keySet();
        assertEquals(2, keys.size());
        assertTrue(keys.contains("FIRST"));
        assertTrue(keys.contains("first"));
        assertTrue(keys.contains("SECOND"));
        assertTrue(keys.contains("second"));
        assertFalse(keys.contains("THIRD"));

        // Verify insertion order is preserved
        Iterator<String> it = keys.iterator();
        assertTrue(it.hasNext());
        assertEquals("first", it.next());
        assertTrue(it.hasNext());
        assertEquals("second", it.next());
        assertFalse(it.hasNext());

        // Verify values order
        List<String> values = new ArrayList<>(map.values());
        assertEquals(List.of("1", "2"), values);

        // Updating existing key keeps key position
        map.put("FIRST", "100");
        assertEquals("100", map.get("first"));
        assertEquals(2, map.size());
        assertEquals("first", map.keySet().iterator().next());
    }

    @SuppressWarnings("unlikely-arg-type")
    @Test
    void testNonStringKeyOperations() {
        CaseInsensitiveLinkedHashMap<String> map = new CaseInsensitiveLinkedHashMap<>();
        map.put("123", "numericKey");

        // Passing Integer object
        assertEquals("numericKey", map.get(123));
        assertTrue(map.containsKey(123));
        assertEquals("default", map.getOrDefault(456, "default"));

        // Custom object with toString()
        Object keyObj = new Object() {
            @Override
            public String toString() {
                return "123";
            }
        };
        assertEquals("numericKey", map.get(keyObj));
        assertTrue(map.containsKey(keyObj));
        assertEquals("numericKey", map.remove(keyObj));
        assertFalse(map.containsKey(123));
    }

    @Test
    void testPutIfAbsent() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();

        assertNull(map.putIfAbsent(null, "val"));

        assertNull(map.putIfAbsent("Foo", "bar"));
        assertEquals("bar", map.get("FOO"));

        // Present key case-insensitively should not update value
        assertEquals("bar", map.putIfAbsent("FOO", "baz"));
        assertEquals("bar", map.get("foo"));
    }

    @Test
    void testComputeIfAbsent() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();

        assertNull(map.computeIfAbsent(null, k -> "val"));

        AtomicBoolean computed = new AtomicBoolean(false);
        String val = map.computeIfAbsent("Alpha", k -> {
            computed.set(true);
            assertEquals("alpha", k); // mapping function receives lowercase key
            return "computedValue";
        });

        assertTrue(computed.get());
        assertEquals("computedValue", val);
        assertEquals("computedValue", map.get("ALPHA"));

        // Present key: function should not be executed
        computed.set(false);
        String existing = map.computeIfAbsent("ALPHA", k -> {
            computed.set(true);
            return "shouldNotCompute";
        });

        assertFalse(computed.get());
        assertEquals("computedValue", existing);

        // Function returning null should not put entry
        assertNull(map.computeIfAbsent("Beta", k -> null));
        assertFalse(map.containsKey("beta"));
    }

    @Test
    void testCompute() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();

        assertNull(map.compute(null, (k, v) -> "val"));

        // Compute on absent key
        String res1 = map.compute("Item", (k, v) -> {
            assertEquals("item", k);
            assertNull(v);
            return "val1";
        });
        assertEquals("val1", res1);
        assertEquals("val1", map.get("ITEM"));

        // Compute on present key
        String res2 = map.compute("ITEM", (k, v) -> {
            assertEquals("item", k);
            assertEquals("val1", v);
            return "val2";
        });
        assertEquals("val2", res2);
        assertEquals("val2", map.get("item"));

        // Compute returning null removes the entry
        String res3 = map.compute("item", (k, v) -> null);
        assertNull(res3);
        assertFalse(map.containsKey("ITEM"));
    }

    @Test
    void testComputeIfPresent() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();

        assertNull(map.computeIfPresent(null, (k, v) -> "val"));

        // ComputeIfPresent on absent key does nothing
        AtomicBoolean computed = new AtomicBoolean(false);
        assertNull(map.computeIfPresent("Key", (k, v) -> {
            computed.set(true);
            return "val";
        }));
        assertFalse(computed.get());

        // ComputeIfPresent on present key
        map.put("Key", "oldVal");
        String res = map.computeIfPresent("KEY", (k, v) -> {
            assertEquals("key", k);
            assertEquals("oldVal", v);
            return "newVal";
        });
        assertEquals("newVal", res);
        assertEquals("newVal", map.get("key"));

        // Returning null removes entry
        assertNull(map.computeIfPresent("kEy", (k, v) -> null));
        assertFalse(map.containsKey("key"));
    }

    @Test
    void testReplace() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();

        assertNull(map.replace(null, "val"));
        assertFalse(map.replace(null, "oldVal", "newVal"));

        // One-arg replace on absent key returns null
        assertNull(map.replace("Key", "val"));

        // One-arg replace on present key
        map.put("Key", "val1");
        assertEquals("val1", map.replace("KEY", "val2"));
        assertEquals("val2", map.get("key"));

        // Two-arg replace on absent key returns false
        assertFalse(map.replace("OtherKey", "val2", "val3"));

        // Two-arg replace on present key with non-matching old value
        assertFalse(map.replace("KEY", "wrongValue", "val3"));
        assertEquals("val2", map.get("key"));

        // Two-arg replace on present key with matching old value
        assertTrue(map.replace("kEy", "val2", "val3"));
        assertEquals("val3", map.get("KEY"));
    }

    @Test
    void testGetOrDefault() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();
        map.put("Hello", "World");

        assertEquals("World", map.getOrDefault("hello", "default"));
        assertEquals("World", map.getOrDefault("HELLO", "default"));
        assertEquals("default", map.getOrDefault("missing", "default"));
        assertEquals("default", map.getOrDefault(null, "default"));
    }

    @Test
    void testNullValueHandling() {
        Map<String, String> map = new CaseInsensitiveLinkedHashMap<>();
        map.put("NullKey", null);

        assertTrue(map.containsKey("nullkey"));
        assertTrue(map.containsKey("NULLKEY"));
        assertNull(map.get("NULLKEY"));
        assertEquals(1, map.size());

        map.replace("nullkey", null, "notNull");
        assertEquals("notNull", map.get("NullKey"));
    }
}