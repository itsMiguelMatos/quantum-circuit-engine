package io.nidhogg.quantum;
import java.nio.file.Path;
import java.util.*;
public final class Main {
    public static void main(String[] args)throws Exception{
        if(args.length<1||args.length>3){System.out.println("Usage: java -jar dist/app.jar CIRCUIT.qc [SHOTS=4096] [SEED=42]");return;}
        var state=Circuit.read(Path.of(args[0])).execute();int shots=args.length>1?Integer.parseInt(args[1]):4096;long seed=args.length>2?Long.parseLong(args[2]):42;
        long[] counts=state.sample(shots,new Random(seed));
        System.out.printf(Locale.ROOT,"qubits=%d norm=%.12f shots=%d seed=%d%n",state.qubits(),state.norm(),shots,seed);
        System.out.println("basis,real,imaginary,probability,count");
        for(int i=0;i<counts.length;i++)if(state.probability(i)>1e-14||counts[i]>0)System.out.printf(Locale.ROOT,"%s,%.10g,%.10g,%.10g,%d%n",state.basis(i),state.real(i),state.imaginary(i),state.probability(i),counts[i]);
    }
}
