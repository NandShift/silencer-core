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
import java.util.Set;

public class CaseInsensitiveLinkedHashMap {
    public static Map<String, String> createMap() {
        return new LinkedHashMap<>() {
            @Override
            public String put(String key, String value) {
                if (key == null) {
                    return null;
                }
                return super.put(key.toLowerCase(), value);
            }

            @Override
            public String get(Object key) {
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

            @Override
            public String remove(Object key) {
                if (key == null) {
                    return null;
                }
                return super.remove(key.toString().toLowerCase());
            }

            @Override
            public Set<String> keySet() {
                Set<String> set = CaseInsensitiveLinkedHashSet.createSet();
                for (String key : super.keySet()) {
                    set.add(key);
                }
                return set;
            }
        };
    }

    public static Map<String, String> copyOf(Map<String, String> map) {
        Map<String, String> copy = createMap();
        for (Map.Entry<String, String> entry : map.entrySet()) {
            copy.put(entry.getKey(), entry.getValue());
        }
        return copy;
    }

    private CaseInsensitiveLinkedHashMap() {
    }
}