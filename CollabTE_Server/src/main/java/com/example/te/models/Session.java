package com.example.te.models;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


@Getter
@Setter
public class Session {
    // Document said assume only 4 editors
    private static final List<String> predefinedUserIds = List.of(
            "Anonymous Cheetah",
            "Anonymous Llama",
            "Anonymous Unicorn",
            "Anonymous Platypus",
            "Anonymous Otter",
            "Anonymous Sloth",
            "Anonymous Tiger",
            "Anonymous Penguin"
    );


    private int sessionId;
    private SessionCodes sessionCodes; // viwer and editor codes
    private List<String> currentEditorIds; // ids of current editors
    private List<String> availableEditorIds; // other ids available to choose from
    private List<Operation> sessionOperations; // list of operations used in session in order to recreate crdt
    private int numViewers = 0;


    public Session(int sessionId, SessionCodes codes) {
        this.sessionId = sessionId;
        this.sessionCodes = codes;
        this.availableEditorIds = new ArrayList<>(List.of(
                "Anonymous Cheetah", "Anonymous Llama", "Anonymous Unicorn", "Anonymous Platypus",
                "Anonymous Otter", "Anonymous Sloth", "Anonymous Tiger", "Anonymous Penguin"
        ));
        this.currentEditorIds = new ArrayList<>();
        this.sessionOperations = new ArrayList<>();


    }

    public String pickEditorId() {
        String id = availableEditorIds.remove(0);
        currentEditorIds.add(id);
        return id;
    }

    public void incrementViewerCount() {
        numViewers++;
    }
    public void decrementViewerCount() {
        numViewers--;
    }

    public void freeEditorId(UserSessionInfo userSessionInfo) {
        String userId = userSessionInfo.getUserId();
        if (currentEditorIds.remove(userId)) {
            availableEditorIds.add(userId);
        }
    }


}
