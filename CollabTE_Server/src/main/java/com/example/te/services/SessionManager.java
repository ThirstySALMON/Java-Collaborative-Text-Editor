package com.example.te.services;

import com.example.te.models.Operation;
import com.example.te.models.Session;
import com.example.te.models.SessionCodes;
import com.example.te.models.UserSessionInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;


@Service
public class SessionManager {

    // list of all sessions
    private static final List<Session> sessions = new ArrayList<>();
    //hashmap between connection and userinfo
    // this is so that when a disconnection happens i know which connection and which userinfo
    private static final Map<String, UserSessionInfo> connectionIdToUserMap = new HashMap<>();


    private static int sessionCounter = 0;

    // add user to connection userinfo hashmap
    public static void monitorUser(String webSocketSessionId, UserSessionInfo userInfo) {
        connectionIdToUserMap.put(webSocketSessionId, userInfo);
    }
    // remove user from connection userinfo hashmap
    public static UserSessionInfo stopMonitoringUser(String webSocketSessionId) {
        return connectionIdToUserMap.remove(webSocketSessionId);
    }


    public static UserSessionInfo createSession() {
        // Check that these codes are not already used
        String editorCode = UUID.randomUUID().toString();
        String viewerCode = UUID.randomUUID().toString();
        SessionCodes codes = new SessionCodes(editorCode, viewerCode);

        Session session = new Session(++sessionCounter, codes);
        String userId = session.pickEditorId();


        sessions.add(session);

        return new UserSessionInfo(
                session.getCurrentEditorIds(),
                0,
                new ArrayList<>(),
                userId,
                session.getSessionId(),
                editorCode,
                viewerCode,
                "editor"


        );
    }

    // user joined a session using a code
    public static UserSessionInfo userJoinSession(String code) {
        String userId = "";
        // for all sessions in session manager (search if code correct)
        for (Session session : sessions) {
            SessionCodes codes = session.getSessionCodes();
            // depending on type of code what to do
            String codeType = null;
            if (codes.getEditorCode().equals(code)) {
                codeType = "editor";
                userId = session.pickEditorId();
            } else if (codes.getViewerCode().equals(code)) {
                codeType = "viewer";
                session.incrementViewerCount();
            }

            // if found
            if (codeType != null) {

                return new UserSessionInfo(
                        session.getCurrentEditorIds(),
                        session.getNumViewers(),
                        session.getSessionOperations(),
                        userId,
                        session.getSessionId(),
                        codes.getEditorCode(),
                        codes.getViewerCode(),
                        codeType

                );
            }
        }
        return null;
    }

    public static Session getSessionById(int sessionId) {
        for (Session session : sessions) {
            if (session.getSessionId() == sessionId) {
                return session;
            }
        }
        return null;
    }

    public static void addToOperationList(int sessionId, Operation operation) {
        Session session = getSessionById(sessionId);
        session.getSessionOperations().add(operation);

    }
}

