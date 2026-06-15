/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

public record ResultSet<K, V>(LinkedHashSet<K> successSet, LinkedHashMap<K, V> failMap) {
}
