package com.example.te.controller;

import com.example.te.models.Operation;
import com.example.te.models.UserSessionInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;
import com.example.te.services.SessionManager;

import java.util.ArrayList;


// Controller → the part that receives client requests (messages, HTTP calls) and handles them.
@Controller
public class TEController {

    @Autowired
    private SessionManager sessionManager;
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // Message sent when user creates -> send back to same userSession info
    @MessageMapping("/te/create")
    @SendToUser("/queue/userSessionInfo")

    public UserSessionInfo userCreateSession(SimpMessageHeaderAccessor headerAccessor
    ) {
        // Create session and send back all the info they need
        UserSessionInfo userSessionInfo = SessionManager.createSession();
        System.out.println("User created a session: " + userSessionInfo.getSessionId());
        SessionManager.monitorUser(headerAccessor.getSessionId(), userSessionInfo);

        return userSessionInfo;
    }

    // Message sent when user join -> send back userSessionInfo + tell other clients
    @MessageMapping("/te/join")
    @SendToUser("/queue/userSessionInfo")
    public UserSessionInfo userJoinSession(
            // extract code
            @Payload String code,
            SimpMessageHeaderAccessor headerAccessor
    ) {
        // get user info
        UserSessionInfo userInfo = SessionManager.userJoinSession(code);
        // if session not found -> tell the user and return null
        if (userInfo == null) {

            System.out.println("User entered incorrect code");
            // return empty session info to tell client that session was not found

            return new UserSessionInfo(new ArrayList<>(),
                    0,
                    new ArrayList<>(),
                    "",
                    0,
                    "",
                    "",
                    "")
                    ;
        }

        // send to everyone subscribed to this session that a new user has joined
        messagingTemplate.convertAndSend(
                "/topic/session/join/" + userInfo.getSessionId(),
                userInfo.getUserId()
        );

        sessionManager.monitorUser(headerAccessor.getSessionId(), userInfo);
        System.out.println("User " + userInfo.getUserId() + " Entered session: " + userInfo.getSessionId());
        return userInfo;
    }

    // When operation sent to server relay it to everyone subscribed to that server.
    @MessageMapping("/te/operation/{sessionId}")
    public void handleOperation(
            // extract session id and operation
            @DestinationVariable int sessionId,
            @Payload Operation operation
    ) {

        // store operation in operation list to be able to rebuild crdt for new users
        sessionManager.addToOperationList(sessionId, operation);


        messagingTemplate.convertAndSend(
                "/topic/session/operation/" + sessionId,
                operation
        );
        System.out.println("User sent an operation");
    }
}


