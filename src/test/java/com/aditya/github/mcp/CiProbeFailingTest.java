package com.aditya.github.mcp;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

/** Throw-away test for TASK-003 T-CI-02. Never merged. */
class CiProbeFailingTest {

    @Test
    void failsOnPurpose() {
        fail("T-CI-02: deliberate failure to prove that CI fails the check");
    }
}
