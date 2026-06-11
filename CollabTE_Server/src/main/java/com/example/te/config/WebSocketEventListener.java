package com.example.te.config;

import com.example.te.models.Session;
import com.example.te.models.UserSessionInfo;
import com.example.te.services.SessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

// java bean
@Component
// Required Args create any final object so i dont have to manually create
@RequiredArgsConstructor
// for logging (if u'll use)
@Slf4j
public class WebSocketEventListener {
    private final SimpMessageSendingOperations messageTemplate;
    @Autowired
    private SessionManager sessionManager;

    // Handle when user disconnects
    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {

        // get exact connection id
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String connectionId = headerAccessor.getSessionId();
        // get their UserSession info using hashmap in session manager
        UserSessionInfo userSessionInfo = SessionManager.stopMonitoringUser(connectionId);
        // if no user was found then no connection
        if (userSessionInfo != null) {
            // get session user was in
            Session session = SessionManager.getSessionById(userSessionInfo.getSessionId());
            // if editor free id he used
            // if viewer just decrement session
            if("editor".equalsIgnoreCase(userSessionInfo.getCodeType()))
            {
                session.freeEditorId(userSessionInfo);
            }
            else{
                session.decrementViewerCount();
            }

            // send to everyone in session that user left
            String destination = "/topic/session/leave/" + userSessionInfo.getSessionId();
            messageTemplate.convertAndSend(destination, userSessionInfo);

            System.out.println(userSessionInfo.getUserId() + " sent to all in " + userSessionInfo.getSessionId() + " that they left.");
        }
    }
}
