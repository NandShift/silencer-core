/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * A generic LinkedHashMap where string keys are always evaluated case-insensitively.
 * 
 * @param <V> The type of mapped values
 */
public class CaseInsensitiveLinkedHashMap<V> extends LinkedHashMap<String, V> {

    /**
     * Constructs an empty insertion-ordered instance.
     */
    public CaseInsensitiveLinkedHashMap() {
        super();
    }

    /**
     * Copy constructor (replaces the static copyOf method).
     * Creates a shallow copy of the provided map, converting all keys to lowercase.
     * 
     * @param map The map whose mappings are to be placed in this map.
     */
    public CaseInsensitiveLinkedHashMap(Map<String, ? extends V> map) {
        super();
        if (map != null) {
            this.putAll(map);
        }
    }

    @SuppressWarnings("null")
    @Override
    public V put(String key, V value) {
        if (key == null) {
            return null;
        }
        return super.put(key.toLowerCase(), value);
    }

    @SuppressWarnings("null")
    @Override
    public V get(Object key) {
        if (key == null) {
            return null;
        }
        return super.get(key.toString().toLowerCase());
    }

    @Override
    public boolean containsKey(Object key) {
        if (key == null) {
            return false;
        }
        return super.containsKey(key.toString().toLowerCase());
    }

    @SuppressWarnings("null")
    @Override
    public V remove(Object key) {
        if (key == null) {
            return null;
        }
        return super.remove(key.toString().toLowerCase());
    }

    @Override
    public void putAll(Map<? extends String, ? extends V> m) {
        for (Map.Entry<? extends String, ? extends V> e : m.entrySet()) {
            this.put(e.getKey(), e.getValue());
        }
    }

    // --- Java 8 Map Method Overrides ---

    @SuppressWarnings("null")
    @Override
    public V computeIfAbsent(String key, Function<? super String, ? extends V> mappingFunction) {
        if (key == null) {
            return null;
        }
        return super.computeIfAbsent(key.toLowerCase(), mappingFunction);
    }

    @SuppressWarnings("null")
    @Override
    public V putIfAbsent(String key, V value) {
        if (key == null) {
            return null;
        }
        return super.putIfAbsent(key.toLowerCase(), value);
    }

    @SuppressWarnings("null")
    @Override
    public V compute(String key, BiFunction<? super String, ? super V, ? extends V> remappingFunction) {
        if (key == null) {
            return null;
        }
        return super.compute(key.toLowerCase(), remappingFunction);
    }

    @SuppressWarnings("null")
    @Override
    public V computeIfPresent(String key, BiFunction<? super String, ? super V, ? extends V> remappingFunction) {
        if (key == null) {
            return null;
        }
        return super.computeIfPresent(key.toLowerCase(), remappingFunction);
    }

    @SuppressWarnings("null")
    @Override
    public V replace(String key, V value) {
        if (key == null) {
            return null;
        }
        return super.replace(key.toLowerCase(), value);
    }

    @Override
    public boolean replace(String key, V oldValue, V newValue) {
        if (key == null) {
            return false;
        }
        return super.replace(key.toLowerCase(), oldValue, newValue);
    }

    @Override
    public V getOrDefault(Object key, V defaultValue) {
        if (key == null) {
            return defaultValue;
        }
        return super.getOrDefault(key.toString().toLowerCase(), defaultValue);
    }
}