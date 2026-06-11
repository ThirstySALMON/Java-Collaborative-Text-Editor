/// *package com.example.te.client;
//
//import java.lang.reflect.Type;
//
//import com.example.te.models.Operation;
//import com.example.te.models.UserSessionInfo;
//import org.springframework.messaging.converter.MappingJackson2MessageConverter;
//import org.springframework.messaging.simp.stomp.StompFrameHandler;
//import org.springframework.messaging.simp.stomp.StompHeaders;
//import org.springframework.messaging.simp.stomp.StompSession;
//import org.springframework.web.socket.client.standard.StandardWebSocketClient;
//import org.springframework.web.socket.messaging.WebSocketStompClient;
//
//import org.springframework.messaging.simp.stomp.StompCommand;
//import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
//
//public class SecondaryController {
//
//
//    private StompSession stompSession;
//    private UserSessionInfo userSessionInfo;
//
//
//    private void connectToWebSocket() {
//        try {
//
//            // Create WebSocket client
//            WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
//            // Use json message converter for chat message objects
//            stompClient.setMessageConverter(new MappingJackson2MessageConverter());
//
//            // Connect to the WebSocket server
//            String url = "ws://localhost:8080/ws";
//            this.stompSession = stompClient.connect(url, new MyStompSessionHandler()).get();
//
//
//        } catch (Exception e) {
//            e.printStackTrace();
//
//        }
//    }
//
//
//    // TODO: Subscribe to user sending an operation
//
//
//    // WebSocket function when you want to create a session
//    public void WSCreateSession() {
//        // Connect to the web socket (if no connection already exists)
//        if (stompSession == null || !stompSession.isConnected()) {
//            connectToWebSocket();
//        }
//
//        // Send at this destination a message + null bcz no payload needed there
//        stompSession.send("/app/te/create", null);
//        allSubscriptions();
//
//
//    }
//
//    // WebSocket function when you want to join a session
//    public void WSJoinSession(String code) {
//        // Connect to the web socket (if no connection already exists)
//        if (stompSession == null || !stompSession.isConnected()) {
//            connectToWebSocket();
//        }
//
//        // Send at this destination a message + your code
//        stompSession.send("/app/te/join", code);
//        allSubscriptions();
//
//
//    }
//
//    private void allSubscriptions() {
//
//        // Subscribe to receiving your own user info (due to creating or joining)
//        stompSession.subscribe("/user/queue/userSessionInfo", new StompFrameHandler() {
//
//            // What is the type of object they received along with this msg
//            @Override
//            public Type getPayloadType(StompHeaders headers) {
//                return UserSessionInfo.class;
//            }
//
//            // What happens when they receive msg
//            @Override
//            public void handleFrame(StompHeaders headers, Object payload) {
//                UserSessionInfo userInfo = (UserSessionInfo) payload;
//                userSessionInfo = userInfo;
//                // WS is in a background thread and only java fx thread can run ui stuff
//                // this tells java fx to do what is inside
//                Platform.runLater(() -> {
//                /* TODO: UI CODE HERE
//                1) Switch to other screen (check if can be done her)
//                2) Editor and viewer code should appear in their place
//                3) Under Users put this user's id here (1)
//                4) CodeType is editor so they can edit
//                 */
//
//                    System.out.println("Received UserSessionInfo:");
//
//                    System.out.println("Session ID: " + userInfo.sessionId());
//                    System.out.println("User ID: " + userInfo.userId());
//                });
//            }
//        });
//        // Subscribe to another user joining
//        stompSession.subscribe("/topic/session/join/" + userSessionInfo.sessionId(), new StompFrameHandler() {
//
//            // We receive user id which is a string
//            @Override
//            public Type getPayloadType(StompHeaders headers) {
//                return String.class;
//            }
//
//            @Override
//            public void handleFrame(StompHeaders headers, Object payload) {
//                String joinedUserId = (String) payload;
//
//                Platform.runLater(() -> {
//            /* TODO: UI CODE HERE
//               1) Show new user ID under the "Users" list
//
//             */
//                    System.out.println("New user joined the session: " + joinedUserId);
//                });
//            }
//        });
//
//        // Subscribe to an operation being sent
//        stompSession.subscribe("/topic/session/operation/" + userSessionInfo.sessionId(), new StompFrameHandler() {
//
//            // We receive operation
//            @Override
//            public Type getPayloadType(StompHeaders headers) {
//                return Operation.class;
//            }
//
//            @Override
//            public void handleFrame(StompHeaders headers, Object payload) {
//                Operation operationReceived = (Operation) payload;
//
//                Platform.runLater(() -> {
//            /* TODO: UI CODE HERE + CRDT
//               1) Cal crdt function to unpack operation and add to crdt
//               2) Reflect it in ui
//
//             */
//                    System.out.println("New operation");
//                });
//            }
//        });
//
//
//    }
//
//}
//
//class MyStompSessionHandler extends StompSessionHandlerAdapter {
//    @Override
//    public void afterConnected(StompSession session, StompHeaders connectedHeaders) {
//        System.out.println("Connected to WebSocket server!");
//    }
//
//    @Override
//    public void handleException(StompSession session, StompCommand command, StompHeaders headers, byte[] payload, Throwable exception) {
//        System.err.println("An error occurred: " + exception.getMessage());
//    }
//} */
//
//
//
//
//
//
//
//
//
//
//
//
//
//
