package ru.znanie.next;

/** Deterministic calculations shared by the physics lab and its unit tests. */
public final class PhysicsLabMath {
    private PhysicsLabMath() {}
    public static double pendulumPeriodSeconds(int lengthCm) {
        double lengthMetres=Math.max(1,lengthCm)/100.0;
        return 2.0*Math.PI*Math.sqrt(lengthMetres/9.81);
    }
    public static double circuitCurrentAmps(int voltage,boolean closed,double resistanceOhms) {
        if(!closed||resistanceOhms<=0.0)return 0.0;
        return voltage/resistanceOhms;
    }
    public static double inclineForceNewtons(double massKg,int angleDegrees) {
        return Math.max(0.0,massKg)*9.81*Math.sin(Math.toRadians(Math.max(0,Math.min(90,angleDegrees))));
    }
    public static boolean experimentPassed(int mode,int value,boolean circuitClosed) {
        if(mode==0)return value>=75;
        if(mode==1)return circuitClosed&&value>=5;
        if(mode==2)return value>=35&&value<=50;
        return false;
    }
}