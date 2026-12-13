package io.nidhogg.quantum;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Immutable circuit parsed from a deliberately small, non-executable text format. */
public final class Circuit {
    public enum Gate { H,X,Y,Z,S,T,RX,RY,RZ,CX,CZ,SWAP }
    public record Operation(Gate gate,int a,int b,double angle) {}
    private final int qubits;
    private final List<Operation> operations;
    public Circuit(int qubits,List<Operation> operations) {
        if(qubits<1||qubits>20||operations.size()>10000)throw new IllegalArgumentException("Circuit bounds exceeded");
        this.qubits=qubits;this.operations=List.copyOf(operations);
        for(var o:this.operations){Objects.requireNonNull(o.gate());if(o.a()<0||o.a()>=qubits)throw new IllegalArgumentException("Invalid qubit");
            if(two(o.gate())&&(o.b()<0||o.b()>=qubits||o.a()==o.b()))throw new IllegalArgumentException("Invalid qubit pair");
            if(rotation(o.gate())&&!Double.isFinite(o.angle()))throw new IllegalArgumentException("Invalid angle");}
    }
    private static boolean two(Gate g){return g==Gate.CX||g==Gate.CZ||g==Gate.SWAP;}
    private static boolean rotation(Gate g){return g==Gate.RX||g==Gate.RY||g==Gate.RZ;}
    public List<Operation> operations(){return operations;}
    public StateVector execute(){
        var s=new StateVector(qubits);
        for(var o:operations)switch(o.gate()){
            case H->s.h(o.a());case X->s.x(o.a());case Y->s.y(o.a());case Z->s.z(o.a());
            case S->s.phase(o.a(),Math.PI/2);case T->s.phase(o.a(),Math.PI/4);
            case RX->s.rx(o.a(),o.angle());case RY->s.ry(o.a(),o.angle());case RZ->s.rz(o.a(),o.angle());
            case CX->s.cx(o.a(),o.b());case CZ->s.cz(o.a(),o.b());case SWAP->s.swap(o.a(),o.b());
        }
        return s;
    }
    public static Circuit read(Path file)throws IOException{
        if(Files.size(file)>1024*1024)throw new IOException("Circuit file exceeds 1 MiB");
        int n=0,number=0;var ops=new ArrayList<Operation>();
        try(var reader=Files.newBufferedReader(file)){
            String line;while((line=reader.readLine())!=null){number++;String[] p=line.split("#",2)[0].strip().split("\\s+");if(p[0].isEmpty())continue;
                try{
                    if(n==0){if(p.length!=2||!p[0].equalsIgnoreCase("qubits"))throw new IllegalArgumentException("Expected qubits N");n=Integer.parseInt(p[1]);if(n<1||n>20)throw new IllegalArgumentException("1..20 qubits");continue;}
                    Gate g=Gate.valueOf(p[0].toUpperCase(Locale.ROOT));int argc=two(g)||rotation(g)?3:2;
                    if(p.length!=argc||ops.size()>=10000)throw new IllegalArgumentException("Operand count or operation limit");
                    ops.add(new Operation(g,Integer.parseInt(p[1]),two(g)?Integer.parseInt(p[2]):-1,rotation(g)?Double.parseDouble(p[2]):0));
                }catch(IllegalArgumentException ex){throw new IOException("Line "+number+": "+ex.getMessage(),ex);}
            }
        }
        if(n==0)throw new IOException("Missing qubit count");return new Circuit(n,ops);
    }
}
