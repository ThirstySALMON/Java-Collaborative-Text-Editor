package com.example.userclientfx;/*TODO
 * -RGA data structure (RGA)
 *       -Sentinel Head
 *       -Node
 *           -val
 *           -Children
 *           -Parent
 *           -Timestamp
 *           -visible
 *       -Insertion
 *       -Deletion
 *       -Undelete (for undo and redo)
 *       -undo and redo
 *
 *
 *
 * -Unique identifier for ordering ( Timestamp Clocks) Done
 * -Handle Insertion Done
 * -Handle Deletion Done
 * -Handle Paste ( also undo and redo of paste)
 * -Merge Function Done
 * -Redo and undo (stack)
 * */

import java.time.Instant;
import java.util.HashMap;
import java.util.Objects;
import java.util.Stack;

public class CRDT {

    treeNode root;
    int userID;
    int indexreached;
    HashMap<String ,treeNode> cache;
    String ROOT_ID;
    String Test_ID;
    private Stack<Operation> undoStack;
    private Stack<Operation> redoStack;
    private final int MAX_UNDO_REDO = 3; // Maximum 3 operations to remember

    // Instant.now() can repeat, which would give two chars the same id. Bump it
    // so every node from this client gets a unique, increasing timestamp.
    private Instant lastTimestamp = Instant.EPOCH;

    private int visibleIdxCounter; // used by visibleIndexOf

    public synchronized Instant nextTimestamp() {
        Instant now = Instant.now();
        if (!now.isAfter(lastTimestamp)) {
            now = lastTimestamp.plusNanos(1);
        }
        lastTimestamp = now;
        return now;
    }


    public CRDT(int userID) {
        this.userID = userID;
        this.indexreached = 0;
        this.root = new treeNode('\0', 0, null);  // Changed from -1 to 0
        this.cache = new HashMap<>();
        this.ROOT_ID = "0";  // Changed from "-1" to "0"
        cache.put("0", null);  // Changed from "-1" to "0"
        this.undoStack = new Stack<>();
        this.redoStack = new Stack<>();
    }

    public void trackOperation(Operation op) {
        undoStack.push(op);
        // Clear redo stack when new operation is performed
        redoStack.clear();
        // Limit undo stack size
        if (undoStack.size() > MAX_UNDO_REDO) {
            undoStack.remove(0); // Remove oldest operation
        }
    }

    private Operation createInverseOperation(Operation original) {
        switch (original.getOp()) {
            case 0: // Insert becomes delete
                return new Operation(1, original.getParentID(), original.getUserID(),
                        Instant.now().toString(), null, '\0');
            case 1: // Delete becomes insert
                return new Operation(0, original.getParentID(), original.getUserID(),
                        original.getTimestamp(), null, original.getVal());
            case 2: // Paste becomes series of deletes
                // For simplicity, we'll treat paste as a single operation
                return new Operation(1, original.getParentID(), original.getUserID(),
                        Instant.now().toString(), original.getText(), '\0');
            default:
                return null;
        }
    }

    public Operation undo() {
        if (undoStack.isEmpty() || undoStack.size() > MAX_UNDO_REDO) {
            return null;
        }

        Operation op = undoStack.pop();
        Operation inverse = createInverseOperation(op);
        redoStack.push(op);

        return inverse;
    }

    public Operation redo() {
        if (redoStack.isEmpty() || redoStack.size() > MAX_UNDO_REDO) {
            return null;
        }

        Operation op = redoStack.pop();
        // Push the inverse back to undo stack
        Operation inverse = createInverseOperation(op);
        undoStack.push(inverse);
        return op;
    }

    // Fallback if node for some reason not in cache
    private treeNode findNode( treeNode root, treeNode target){
        if (root == null){
            return null;
        }
        if (root.Children.isEmpty()){
            return null;
        }
        if (target == null){
            return null;
        }

        for(treeNode n : root.Children){
            treeNode find = findNode(n ,  target);
            if (find != null && find.userID == target.userID && find.timeStamp== target.timeStamp){
                return find;
            }
        }


        return null;

    }


    //For local inserts
    public void insertByIndex(char val , int userID, int index){

        indexreached = 0;
        treeNode parent = findByIndex(root , index);
        treeNode newNode = new treeNode(val , userID , parent);

        if (parent == null){
            root.Children.add(newNode);
            cache.put(newNode.getID() , newNode);
            return;
        }
        parent.Children.add(newNode);
        cache.put(newNode.getID() , newNode);


    }

    // For remote OPS   //
    public String insertByNode( String parentID , char val , int userID){

        treeNode parent = cache.get(parentID);
        treeNode child = new treeNode(val , userID ,parent );

        if (Objects.equals(parentID, "0")){
            root.Children.add(child);
            cache.put(child.getID(), child);
            return child.getID();
        }

        if (cache.containsKey(parentID)){
            parent.Children.add(child);
            cache.put(child.getID(), child);
            return child.getID();
        }
        return ROOT_ID;
    }

    // For remote OPS   //
    public String insertByNodeforOP( String parentID , char val , int userID, String now){

        treeNode parent = cache.get(parentID);
        treeNode child = new treeNode(val , userID ,parent , now);

        if (Objects.equals(parentID, "0")){
            root.Children.add(child);
            cache.put(child.getID(), child);
            return child.getID();
        }

        if (cache.containsKey(parentID)){
            parent.Children.add(child);
            cache.put(child.getID(), child);
            return child.getID();
        }
        return ROOT_ID;
    }



    // For local deletes
    public void deleteByIndex(int index){

        indexreached = 0;
        treeNode target = findByIndex(root,index);
        if (target != null) {
            target.visible = false;
        }


    }

    //For remote deletes
    public void deleteByNode(String parentID){
        if (cache.containsKey(parentID)){
            if (cache.get(parentID) != null)
                cache.get(parentID).visible = false;
        }
    }

    // undo of a delete (or redo of an insert) brings a node back by id
    public void unDeleteByNode(String nodeID){
        if (cache.containsKey(nodeID)){
            if (cache.get(nodeID) != null)
                cache.get(nodeID).visible = true;
        }
    }

    // position of a node among the visible characters, or -1. lets us keep the
    // caret in place when someone else edits before it.
    public int visibleIndexOf(String nodeID){
        treeNode target = cache.get(nodeID);
        if (target == null){
            return -1;
        }
        visibleIdxCounter = 0;
        return findVisibleIndex(root, target);
    }

    private int findVisibleIndex(treeNode node, treeNode target){
        for (treeNode child : node.Children){
            if (child == target){
                return child.visible ? visibleIdxCounter : -1;
            }
            if (child.visible){
                visibleIdxCounter++;
            }
            int res = findVisibleIndex(child, target);
            if (res != -1){
                return res;
            }
        }
        return -1;
    }


    // For local undeletes
    public void unDeleteByIndex(int index){
        indexreached = 0;
        treeNode target = findByIndex(root,index);
        if (target != null) {
            target.visible = true;
        }
    }

    // For local pastes
    public void pasteLocal(String text ,int index){
        indexreached = 0;
        treeNode parent = findByIndex(root , index);
        String parentID ;
        if (parent!= null){
            parentID =parent.getID();
        }
        else{
            parentID = ROOT_ID;
        }
        for (char i : text.toCharArray()){
            parentID = insertByNode(parentID, i , this.userID);
        }
    }

    //For remote pastes
    public void pasteRemote(String text , String parentID , int userID){
        for (char i : text.toCharArray()) {
            parentID = insertByNode(parentID , i , userID);
        }
    }

    public void pasteRemoteforOP(String text, String parentID, int userID, String now) {
        Instant instant = Instant.parse(now);
        treeNode parent = cache.get(parentID);

        for (char currentChar : text.toCharArray()) {
            String currentTime = instant.toString();
            boolean nodeExists = false;

            // Check if an invisible node with same char and timestamp exists
            if (parent != null) {
                for (treeNode child : parent.Children) {
                    if (!child.visible &&
                            child.val == currentChar &&
                            child.timeStamp.equals(instant) &&
                            child.userID == userID) {

                        // Make the existing node visible
                        child.visible = true;
                        parentID = child.getID();
                        nodeExists = true;
                        break;
                    }
                }
            }

            if (!nodeExists) {
                // Create new node if no matching invisible node found
                parentID = insertByNodeforOP(parentID, currentChar, userID, currentTime);
            }

            instant = instant.plusNanos(1);
            parent = cache.get(parentID); // Update parent for next iteration
        }
    }

    public void unpasteRemoteforOP(String text, String parentID) {
        if (text == null || text.isEmpty() || !cache.containsKey(parentID)) {
            return;
        }

        treeNode currentNode = cache.get(parentID);
        if (currentNode == null) {
            return;
        }


        // For tracking expected timestamp
        Instant expectedTimestamp = currentNode.timeStamp;

        // Process remaining characters
        for (int i = 0; i < text.length(); i++) {
            char expectedChar = text.charAt(i);
            boolean foundNextNode = false;

            // Search children for the next node in the sequence
            for (treeNode child : currentNode.Children) {
                if(i==0){expectedTimestamp = child.timeStamp;}
                if (child.visible &&
                        child.val == expectedChar &&
                        child.timeStamp.equals(expectedTimestamp)) {

                    // Found the next node in the paste sequence
                    child.visible = false;
                    currentNode = child;
                    expectedTimestamp = currentNode.timeStamp.plusNanos(1);
                    foundNextNode = true;
                    break;
                }
            }

            if (!foundNextNode) {
                // Couldn't find the next node in sequence - abort unpaste
                break;
            }
        }
    }


    public String getText(){
        return Serialize(root);
    }
    public treeNode findIndex(int index){
        indexreached = 0; // findByIndex only resets on a hit, so clear it here too
        return findByIndex(root,index);
    }

    private treeNode findByIndex(treeNode rootgiven, int index){

        treeNode Result = null;
        if (index == -1){
            return null;
        }


        if(rootgiven.Children.isEmpty()){
            return null;
        }

        for (treeNode child : rootgiven.Children){

            indexreached++;
            if(indexreached == index) {
                indexreached = 0;
                return child;
            }
            if (!child.visible){
                indexreached--;
            }
            Result = findByIndex(child,index);
            if (Result!=null) {
                indexreached = 0;
                return Result;
            }
        }
        return null;

    }

    private String Serialize(treeNode root){
        StringBuilder str = new StringBuilder();

        for (treeNode child : root.Children){
            if (child.visible){
                str.append(child.val);
                String s = Serialize(child);
                str.append(s);

            }else{
                String s = Serialize(child);
                str.append(s);
            }
        }
        return str.toString();

    }

    public Operation pack(int operation,String parentID,int userID,Instant now,String text,char val){
        if(text == null && val == ' '){
            return new Operation(operation,parentID,userID,now.toString(),null,'\0');
        }else if(val == ' '){
            return new Operation(operation,parentID,userID,now.toString(),text,'\0');
        }else{
            return new Operation(operation,parentID,userID,now.toString(),null,val);
        }
    }

    public void unpack(Operation op){
        switch (op.getOp()){
            case 0:
                this.insertByNodeforOP(op.getParentID(),op.getVal(),op.getUserID(),op.getTimestamp());
                break;
            case 1:
                if(op.getVal() == ' ' && Objects.equals(op.getText(), "")){
                    this.deleteByNode(op.getParentID());
                }else{
                    this.unpasteRemoteforOP(op.getText() , op.getParentID());
                }
                break;
            case 2:
                this.pasteRemoteforOP(op.getText(), op.getParentID(), op.getUserID(), op.getTimestamp());
                break;
            case 3: // undelete by node id (undo of a delete / redo of an insert)
                this.unDeleteByNode(op.getParentID());
                break;
            default:
                break;
        }
    }


}
