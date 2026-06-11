// SessionCodes.java
package com.example.te.models;

import lombok.Getter;

@Getter
public class SessionCodes {
    private String editorCode;
    private String viewerCode;

    public SessionCodes(String editorCode, String viewerCode) {
        this.editorCode = editorCode;
        this.viewerCode = viewerCode;
    }

}
