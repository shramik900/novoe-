package ru.znanie.next;

/** Pure graph math helpers shared by the UI and JVM unit tests. */
public final class AlgebraGraphMath {
    private AlgebraGraphMath(){}
    public static boolean isOnGraph(float x,float y,int slope,int intercept){
        return Math.abs(y-(slope*x+intercept))<0.35f;
    }
}
