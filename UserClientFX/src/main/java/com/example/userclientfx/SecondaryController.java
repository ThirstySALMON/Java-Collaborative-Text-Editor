package com.example.userclientfx;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.example.userclientfx.communication.ClientController;
import com.example.userclientfx.communication.EditorController;
import com.example.userclientfx.communication.models.UserSessionInfo;

import javafx.application.Platform;
import javafx.scene.control.Alert;

import org.springframework.messaging.converter.CompositeMessageConverter;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.simp.stomp.StompCommand;

import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.Transport;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;

import java.lang.reflect.Type;
import java.util.Objects;

/**
 * Handles all low‑level websocket logic and pushes UI events to the JavaFX thread.
 * <p>!!! All original comments and println statements are left intact, only TODOs were filled. </p>
 */
public class SecondaryController {
    private static EditorController editorController;
    private static ClientController clientController;
    private static StompSession stompSession;
    private static UserSessionInfo userSessionInfo;
    private static CRDT my_Tree;
    //buffer to keep track of users
    private static volatile UserSessionInfo pendingUpdateFrame = null;
    private static final List<String> pendingJoins = new ArrayList<>();

    private static boolean connected = false; // track WS state so UI can block actions until true
    SecondaryController(){


    }

    public static void setClientController(ClientController controller) {
        clientController = controller;
    }

    public static void setEditorController(EditorController controller) {
        editorController = controller;
    }

    public static void set_Tree(CRDT tree){
        my_Tree = tree;
        System.out.println("Tree set");
    }


    private static void connectToWebSocket() {
        if (connected) return; // already connected
        try {
            List<Transport> transports = Collections.singletonList(new WebSocketTransport(new StandardWebSocketClient()));
            SockJsClient sockJsClient = new SockJsClient(transports);
            WebSocketStompClient stomp = new WebSocketStompClient(sockJsClient);

            MappingJackson2MessageConverter jackson = new MappingJackson2MessageConverter();
            jackson.setStrictContentTypeMatch(false);

            stomp.setMessageConverter(new CompositeMessageConverter(List.of(jackson, new StringMessageConverter())));

            // override with -Dcollabte.server=HOST:PORT (or COLLABTE_SERVER env) to
            // point at another machine on the LAN; defaults to localhost
            String host = System.getProperty("collabte.server",
                    System.getenv().getOrDefault("COLLABTE_SERVER", "localhost:8081"));
            String url = "http://" + host + "/ws";
            stompSession = stomp.connect(url, new MyStompSessionHandler()).get();
            connected = true;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Error connecting to WebSocket");
        }
    }



    public static boolean isConnected() { return connected && stompSession!=null && stompSession.isConnected(); }

    public static void WSCreateSession(String content) {
        if (!isConnected()) connectToWebSocket();
        if (!isConnected()) return; // could not connect, nothing more to do

        userInfoSubscription(content);
        stompSession.send("/app/te/create", null);
    }

    public static void WSJoinSession(String code) {
        if (!isConnected()) connectToWebSocket();
        if (!isConnected()) {
            Platform.runLater(() -> new Alert(Alert.AlertType.ERROR,"Cannot reach server. Check network and try again").showAndWait());
            return;
        }
        userInfoSubscription(null);
        stompSession.send("/app/te/join", code);
    }

    public static void WSSendOperation(Operation operation) {
        if (!isConnected()) {
            Platform.runLater(() -> new Alert(Alert.AlertType.ERROR,"Cannot send operation. No connection to server.").showAndWait());
            return;
        }

        if (userSessionInfo != null) {
            // Make sure the operation has the correct user ID if not already set
            if (operation.getUserID() == 0) {
                try {
                    operation.setUserID(Integer.parseInt(userSessionInfo.getUserId()));
                } catch (NumberFormatException e) {
                    System.err.println("Error parsing user ID: " + e.getMessage());
                }
            }


            stompSession.send("/app/te/operation/" + userSessionInfo.getSessionId(), operation);
            System.out.println("Sent operation: " + operation);
        }
    }


    private static void userInfoSubscription(String content) {
        stompSession.subscribe("/user/queue/userSessionInfo", new StompFrameHandler() {
            @Override public Type getPayloadType(StompHeaders h){return UserSessionInfo.class;}
            @Override public void handleFrame(StompHeaders h,Object payload){
                userSessionInfo=(UserSessionInfo)payload;

                if(userSessionInfo.getSessionId()==0){
                    System.out.println("Incorrect code");
                }else{
                    System.out.println("Received UserSessionInfo:");
                    System.out.println("Session ID: "+userSessionInfo.getSessionId());
                    System.out.println("User ID: "+userSessionInfo.getUserId());
                    System.out.println("Editor code: "+userSessionInfo.getEditorCode());
                    System.out.println("Viewer code: "+userSessionInfo.getViewerCode());
                    System.out.println("Code type: "+userSessionInfo.getCodeType());
                    System.out.println("Names of active editors: "+userSessionInfo.getCurrentEditorIds());
                    System.out.println("Num viewers; "+userSessionInfo.getNumViewers());
                    System.out.println("Operation list: "+userSessionInfo.getOperationList());
                    otherSubscriptions();
                }

                Platform.runLater(() -> {
                    if (userSessionInfo.getSessionId() == 0) {
                        new Alert(Alert.AlertType.ERROR,
                                "Incorrect or expired session code.").showAndWait();
                        return;
                    }

                    if (editorController == null) {
                        try {
                            clientController.openWindow(userSessionInfo);// first time
                            editorController.importt(content);

                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    } else {
                        editorController.setSessionInfo(userSessionInfo); // reuse
                    }
                    editorController.apply_net_history(userSessionInfo.getOperationList(),my_Tree);
                    editorController.setViewercountfield(userSessionInfo.getNumViewers());

                    if (pendingUpdateFrame != null) {
                        applySessionUpdate(pendingUpdateFrame);
                        pendingUpdateFrame = null;
                    }
                    for (String j : pendingJoins) editorController.addActiveUser(j);
                    pendingJoins.clear();
                });



            }});
    }

    private static void otherSubscriptions(){

        stompSession.subscribe("/topic/session/join/"+userSessionInfo.getSessionId(), new StompFrameHandler(){
            @Override public Type getPayloadType(StompHeaders h){return String.class;}
            @Override public void handleFrame(StompHeaders h,Object p){
                String id=(String)p;
                System.out.println("New user joined the session: "+id);
                if (editorController == null) {
                    pendingJoins.add(id);
                    return;
                }
                Platform.runLater(()->{
                    if(editorController!=null) {
                        editorController.addActiveUser(id);
                        // Update viewer count if needed
                        if(Objects.equals(userSessionInfo.getCodeType(), "viewer")){
                            editorController.incrementViewercountfield();
                        }
                    }
                });}
        });

        /* operations */
        stompSession.subscribe("/topic/session/operation/"+userSessionInfo.getSessionId(), new StompFrameHandler(){
            @Override public Type getPayloadType(StompHeaders h){return Operation.class;}
            @Override public void handleFrame(StompHeaders h,Object p){
                Operation op=(Operation)p;
                System.out.println("Received operation: " + op);
                Platform.runLater(()->{
                    editorController.Apply_net_op(op,my_Tree);


                });
            }
        });

        /* user left */
        stompSession.subscribe("/topic/session/leave/"+userSessionInfo.getSessionId(), new StompFrameHandler(){
            @Override public Type getPayloadType(StompHeaders h){return UserSessionInfo.class;}
            @Override public void handleFrame(StompHeaders h,Object p){
                UserSessionInfo left=(UserSessionInfo)p;
                System.out.println("Received that "+left.getUserId()+" left our session.");
                Platform.runLater(()->{
                    if(editorController!=null) {
                        editorController.removeActiveUser(left.getUserId());
                        /* Update viewer count */
                        if(Objects.equals(userSessionInfo.getCodeType(), "viewer")){
                            editorController.decrementViewercountfield();
                        }
                    }
                });}
        });

        /* session updates (codes, etc) */
        stompSession.subscribe("/topic/session/update/"+userSessionInfo.getSessionId(), new StompFrameHandler(){
            @Override public Type getPayloadType(StompHeaders h){return UserSessionInfo.class;}
            @Override public void handleFrame(StompHeaders h,Object p){
                UserSessionInfo update=(UserSessionInfo)p;
                System.out.println("Received session update");
                if (editorController == null) {
                    pendingUpdateFrame = update;        // ③ buffer it
                    return;
                }
                applySessionUpdate(update);
                Platform.runLater(()->{
                    if(editorController!=null) {
                        // Update codes
                        editorController.updateSessionCodes(update.getEditorCode(), update.getViewerCode());
                        // Update user list
                        editorController.updateActiveUsers(update.getCurrentEditorIds());
                        // Update viewer count
                        //editorController.updateViewerCount(update.getNumViewers());
                    }
                });}
        });
    }

    private static void applySessionUpdate(UserSessionInfo upd) {
        Platform.runLater(() -> {
            if (editorController == null) return;   // UI not ready → nothing to apply
            editorController.updateSessionCodes(
                    upd.getEditorCode(), upd.getViewerCode());
            editorController.updateActiveUsers(upd.getCurrentEditorIds());
            //editorController.updateViewerCount(upd.getNumViewers());
        });
    }
}

class MyStompSessionHandler extends StompSessionHandlerAdapter {
    @Override public void afterConnected(StompSession s, StompHeaders h){System.out.println("Connected to WebSocket server!");}
    @Override public void handleException(StompSession s, StompCommand c, StompHeaders h, byte[] p, Throwable e){System.err.println("An error occurred: "+e.getMessage());}
    @Override
    public void handleTransportError(StompSession session, Throwable exception) {
        System.err.println("Transport Error: " + exception.getMessage());
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Connection Lost");
            alert.setHeaderText("Disconnected from Server");
            alert.setContentText("The connection to the server has been lost. Please check your network or try again.");
            alert.showAndWait();
            Platform.exit();
        });
    }
}