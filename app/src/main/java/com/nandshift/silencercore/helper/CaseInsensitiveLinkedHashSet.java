/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import java.util.Collection;
import java.util.LinkedHashSet;

/**
 * A LinkedHashSet where string elements are always evaluated case-insensitively.
 */
public class CaseInsensitiveLinkedHashSet extends LinkedHashSet<String> {

    /**
     * Constructs an empty insertion-ordered set.
     */
    public CaseInsensitiveLinkedHashSet() {
        super();
    }

    /**
     * Copy constructor (replaces the static copyOf method).
     * Creates a copy of the provided collection, converting all elements to lowercase.
     * 
     * @param c The collection whose elements are to be placed into this set.
     */
    public CaseInsensitiveLinkedHashSet(Collection<? extends String> c) {
        super();
        if (c != null) {
            this.addAll(c); // Routes through the overridden add() method safely
        }
    }

    @Override
    public boolean add(String e) {
        if (e == null) {
            return false;
        }
        return super.add(e.toLowerCase());
    }

    @Override
    public boolean contains(Object o) {
        if (o == null) {
            return false;
        }
        return super.contains(o.toString().toLowerCase());
    }

    @Override
    public boolean remove(Object o) {
        if (o == null) {
            return false;
        }
        return super.remove(o.toString().toLowerCase());
    }

    /**
     * Defensively override bulk addition to guarantee case-insensitivity 
     * even if the superclass optimization changes in future Java versions.
     */
    @Override
    public boolean addAll(Collection<? extends String> c) {
        boolean modified = false;
        for (String e : c) {
            if (this.add(e)) {
                modified = true;
            }
        }
        return modified;
    }
}