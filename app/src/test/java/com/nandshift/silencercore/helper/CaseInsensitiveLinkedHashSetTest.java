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

import java.util.Set;

import org.junit.jupiter.api.Test;

public class CaseInsensitiveLinkedHashSetTest {

    @Test
    void testConstructorAndBasicOperations() {
        Set<String> set = new CaseInsensitiveLinkedHashSet();

        assertTrue(set.add("Test"));
        assertFalse(set.add("TEST")); // already exists case-insensitively

        assertTrue(set.contains("TEST"));
        assertTrue(set.contains("test"));

        assertFalse(set.add(null));
        assertFalse(set.contains(null));
        assertFalse(set.remove(null));

        assertTrue(set.remove("TeSt"));
        assertFalse(set.contains("Test"));
    }

    @Test
    void testCopyConstructor() {
        Set<String> set = new CaseInsensitiveLinkedHashSet();
        set.add("Data");

        Set<String> copy = new CaseInsensitiveLinkedHashSet(set);
        assertTrue(copy.contains("DATA"));

        Set<String> nullCopy = new CaseInsensitiveLinkedHashSet(null);
        assertTrue(nullCopy.isEmpty());
    }

    @Test
    void testAddAll() {
        Set<String> set = new CaseInsensitiveLinkedHashSet();
        assertTrue(set.addAll(java.util.List.of("One", "TWO", "one")));
        assertEquals(2, set.size());
        assertTrue(set.contains("one"));
        assertTrue(set.contains("two"));
    }
}