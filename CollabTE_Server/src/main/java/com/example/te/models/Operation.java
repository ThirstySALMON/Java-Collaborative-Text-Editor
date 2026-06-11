package com.example.te.models;

import java.time.Instant;

public class
Operation {
    private int op; //1-Insert 2-Delete 3-Paste
    private String parentID;
    private int userID;
    private String timestamp;
    private char val;
    private String text;
    private int userindex;


    public Operation(int op, String parentID, int userID, String timestamp, String text, char val, int userindex) {
        this.op = op;
        this.parentID = parentID;
        this.userID = userID;
        this.timestamp = timestamp;
        this.text = (text != null) ? text : ""; // If there is no paste
        this.val = (val != '\0') ? val : ' ';   // If there is paste
        this.userindex = userindex;
        //if both are null then it is a delete function
    }

    public Operation() {
    }

    public int getUserindex() {return userindex;}
    public void setUserindex(int userindex) {this.userindex = userindex;}
    public int getOp() {
        return op;
    }

    public void setOp(int op) {
        this.op = op;
    }

    public String getParentID() {
        return parentID;
    }

    public void setParentID(String parentID) {
        this.parentID = parentID;
    }

    public char getVal() {
        return val;
    }

    public void setVal(char val) {
        this.val = val;
    }

    public int getUserID() {
        return userID;
    }

    public void setUserID(int userID) {
        this.userID = userID;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}


//    public static void main(String[] var0) {
//        System.out.println("Hello World!");
//        System.out.println("=== Testing CRDT Implementation ===");
//        try {
//            // Test 1: Initialization
//            System.out.println("\nTest 1: Initializing CRDT with userID = 0");
//            CRDT mytree = new CRDT(0);
//            System.out.println("Initial text: " + mytree.getText() + " (should be empty)");
//
//            // Test 2: Basic insertions at end (index -1)
//            System.out.println("\nTest 2: Basic insertions at end (index -1)");
//            mytree.insertByIndex('a', 0, -1);
//            Thread.sleep(1); // Ensure different timestamps
//            mytree.insertByIndex('b', 0, -1);
//            Thread.sleep(1);
//            mytree.insertByIndex('c', 0, -1);
//            Thread.sleep(1);
//            System.out.println("Current text: " + mytree.getText() + " (should be 'cba')");
//
//            // Test 3: Insertions at specific positions
//            System.out.println("\nTest 3: Insertions at specific positions");
//            mytree.insertByIndex('x', 0, 0); // Insert at beginning
//            Thread.sleep(1);
//            mytree.insertByIndex('y', 0, 2); // Insert in middle
//            Thread.sleep(1);
//            mytree.insertByIndex('z', 0, 4); // Insert at end
//            Thread.sleep(1);
//            System.out.println("Current text: " + mytree.getText() + " (should be 'cxbyaz')");
//
//
//
//            int index1 = 3; //test when UI returns index
//            char val = 'w'; //this is what was written
//            int userID1 = 1; //this is user that did the input
//            int operation1 = 0;
//
//            int index2 = 1; //test when UI returns index
//            String text = "hello"; //this is what was written
//            int userID2 = 0; //this is user that did the input
//            int operation2 = 2;
//
//            int index3 = 1; //test when UI returns index
//            int userID3 = 3; //this is user that did the input
//            int operation3 = 1;
//
//            int index4 = 2; //test when UI returns index
//            char val2 = 'P';
//            int userID4 = 1; //this is user that did the input
//            int operation4 = 0;
//
/// /            treeNode parent1 = mytree.findIndex(index1);
/// /            String parentID1 = parent1.getID();
/// /
/// /            treeNode parent2 = mytree.findByIndex(mytree.root, index2);
/// /            String parentID2 = parent2.getID();
/// /
/// /            treeNode parent3 = mytree.findByIndex(mytree.root, index3);
/// /            String parentID3 = parent3.getID();
//
//
//            Operation op1 = mytree.pack(0,parentID1,userID1,Instant.now(),null,val);
//            Thread.sleep(1);
//            Operation op2 = mytree.pack(2,parentID2,userID2,Instant.now(),text,' ');
//            Thread.sleep(1);
//            Operation op3 = mytree.pack(1,parentID3,userID3,Instant.now(),null,' ');
//            Thread.sleep(1);
//
//
//            mytree.unpack(op1);
//            System.out.println("Current text: " + mytree.getText());
//            mytree.unpack(op2);
//            mytree.trackOperation(op2);
//            System.out.println("Current text: " + mytree.getText());
//            Operation undo = mytree.undo();
//            mytree.unpack(undo);
//            System.out.println("Current text: " + mytree.getText());
//            Operation redo = mytree.redo();
//            mytree.unpack(redo);
//            System.out.println("Current text: " + mytree.getText());
//            mytree.unpack(op3);
//            System.out.println("Current text: " + mytree.getText());
//
//            treeNode parent4 = mytree.findByIndex(mytree.root, index4);
//            String parentID4 = parent4.getID();
//            Operation op4 = mytree.pack(0,parentID4,userID4,Instant.now(),null,val2);
//            Thread.sleep(1);
//            mytree.unpack(op4);
//            System.out.println("Current text: " + mytree.getText());
//
//
//
//
//
//
//
//
//        } catch (InterruptedException e){
//            e.printStackTrace();
//        }
//
//
//
//
//


//
//
//    }
//}
