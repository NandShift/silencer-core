/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import java.util.LinkedHashSet;
import java.util.Set;

public class CaseInsensitiveLinkedHashSet {
    public static Set<String> createSet() {
        Set<String> set = new LinkedHashSet<>() {
            @Override
            public boolean contains(Object o) {
                if (o == null) {
                    return false;
                }
                return super.contains(o.toString().toLowerCase());
            }

            @Override
            public boolean add(String e) {
                if (e == null) {
                    return false;
                }
                return super.add(e.toLowerCase());
            }

            @Override
            public boolean remove(Object o) {
                if (o == null) {
                    return false;
                }
                return super.remove(o.toString().toLowerCase());
            }
        };
        return set;
    }

    public static Set<String> copyOf(Set<String> set) {
        Set<String> copy = createSet();
        for (String element : set) {
            copy.add(element);
        }
        return copy;
    }

    private CaseInsensitiveLinkedHashSet() {
    }
}
