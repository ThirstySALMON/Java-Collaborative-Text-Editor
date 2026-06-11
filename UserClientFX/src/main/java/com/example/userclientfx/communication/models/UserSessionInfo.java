package com.example.userclientfx.communication.models;

import com.example.userclientfx.Operation;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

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
