package com.example.userclientfx;

import java.time.Instant;
import java.util.TreeSet;

public class treeNode {
    protected char val;
    protected boolean visible;
    protected Instant timeStamp;
    protected int userID;
    treeNode parent;
    TreeSet<treeNode> Children;
    treeNode(char val , int userID, treeNode parent){
        this.val = val;
        this.userID = userID;
        this.parent = parent;
        timeStamp = Instant.now();
        Children  = new TreeSet<treeNode>((treeNode n1, treeNode n2)-> {
            int timestampComparison = n2.timeStamp.compareTo(n1.timeStamp);
            if (timestampComparison == 0) {
                return Integer.compare(n1.userID, n2.userID);
            }
            return timestampComparison;
        });
        this.visible = true;
    }
    treeNode(char val , int userID, treeNode parent, String now){
        this.val = val;
        this.userID = userID;
        this.parent = parent;
        timeStamp = Instant.parse(now);
        Children  = new TreeSet<treeNode>((treeNode n1, treeNode n2)-> {
            int timestampComparison = n2.timeStamp.compareTo(n1.timeStamp);
            if (timestampComparison == 0) {
                return Integer.compare(n1.userID, n2.userID);
            }
            return timestampComparison;
        });
        this.visible = true;
    }
   public  String getID(){
        return userID + timeStamp.toString();
    }


}
