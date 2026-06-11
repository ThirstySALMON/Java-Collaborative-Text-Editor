// CodeGenerator.java
package com.example.te.utils;

import java.util.UUID;

public class CodeGenerator {

    // universal unique identifier
    public static String generateCode() {
        return UUID.randomUUID().toString();
    }
}
