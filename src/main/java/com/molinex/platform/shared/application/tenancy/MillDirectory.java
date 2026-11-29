package com.molinex.platform.shared.application.tenancy;

import java.util.List;

/** Scalar mill identifiers for trusted background reconstruction tasks. */
public interface MillDirectory {
    List<Long> activeMillIds();
}

