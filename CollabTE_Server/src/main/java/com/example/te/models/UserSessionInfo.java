package com.example.te.models;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Simple JavaBean for user session information.
 * Jackson can auto-convert JSON into this class without extra configuration.
 */
@Data // Generates getters, setters, toString, equals, hashCode
@NoArgsConstructor // Generates no-args constructor
@AllArgsConstructor // Generates all-args constructor
public class UserSessionInfo {
    List<String> currentEditorIds;
    int numViewers;
    List<Operation> operationList;
    private String userId;
    private int sessionId;
    private String editorCode;
    private String viewerCode;
    private String codeType;


}
