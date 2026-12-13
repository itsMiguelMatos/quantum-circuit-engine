package io.nidhogg.quantum;

import java.util.Arrays;
import java.util.random.RandomGenerator;

/** Pure-state simulator. Qubit zero is the least significant basis-index bit. */
public final class StateVector {
    private final int qubits;
    private final double[] re, im;
    public StateVector(int qubits) {
        if (qubits < 1 || qubits > 20) throw new IllegalArgumentException("1..20 qubits required");
        this.qubits = qubits;
        re = new double[1 << qubits]; im = new double[re.length]; re[0] = 1;
    }
    public int qubits() { return qubits; }
    public int dimension() { return re.length; }
    private int mask(int q) {
        if(q < 0 || q >= qubits) throw new IllegalArgumentException("Invalid qubit: " + q);
        return 1 << q;
    }
    private void single(int q, double ar,double ai,double br,double bi,double cr,double ci,double dr,double di) {
        int m = mask(q);
        for(int base=0;base<re.length;base+=m*2) for(int offset=0;offset<m;offset++) {
            int i=base+offset,j=i+m;
            double x=re[i],y=im[i],u=re[j],v=im[j];
            re[i]=ar*x-ai*y+br*u-bi*v; im[i]=ar*y+ai*x+br*v+bi*u;
            re[j]=cr*x-ci*y+dr*u-di*v; im[j]=cr*y+ci*x+dr*v+di*u;
        }
    }
    public void h(int q) { double s=1/Math.sqrt(2); single(q,s,0,s,0,s,0,-s,0); }
    public void x(int q) { single(q,0,0,1,0,1,0,0,0); }
    public void y(int q) { single(q,0,0,0,-1,0,1,0,0); }
    public void z(int q) { phase(q,Math.PI); }
    public void phase(int q,double theta) { finite(theta); single(q,1,0,0,0,0,0,Math.cos(theta),Math.sin(theta)); }
    public void rx(int q,double theta) { finite(theta); double c=Math.cos(theta/2),s=Math.sin(theta/2); single(q,c,0,0,-s,0,-s,c,0); }
    public void ry(int q,double theta) { finite(theta); double c=Math.cos(theta/2),s=Math.sin(theta/2); single(q,c,0,-s,0,s,0,c,0); }
    public void rz(int q,double theta) { finite(theta); double c=Math.cos(theta/2),s=Math.sin(theta/2); single(q,c,-s,0,0,0,0,c,s); }
    private static void finite(double a) { if(!Double.isFinite(a)) throw new IllegalArgumentException("Non-finite angle"); }
    private void swapIndex(int i,int j) { double a=re[i],b=im[i];re[i]=re[j];im[i]=im[j];re[j]=a;im[j]=b; }
    private int[] pair(int a,int b) { if(a==b)throw new IllegalArgumentException("Distinct qubits required");return new int[]{mask(a),mask(b)}; }
    public void cx(int control,int target) { int[] m=pair(control,target);for(int i=0;i<re.length;i++)if((i&m[0])!=0&&(i&m[1])==0)swapIndex(i,i|m[1]); }
    public void cz(int a,int b) { int[] m=pair(a,b);int both=m[0]|m[1];for(int i=0;i<re.length;i++)if((i&both)==both){re[i]=-re[i];im[i]=-im[i];} }
    public void swap(int a,int b) { int[] m=pair(a,b);for(int i=0;i<re.length;i++)if((i&m[0])!=0&&(i&m[1])==0)swapIndex(i,i^m[0]^m[1]); }
    public double probability(int index) { return re[index]*re[index]+im[index]*im[index]; }
    public double real(int index) { return re[index]; }
    public double imaginary(int index) { return im[index]; }
    public double norm() { double total=0;for(int i=0;i<re.length;i++)total+=probability(i);return total; }
    /** Independent repeated measurements of identically prepared states; no mutation. */
    public long[] sample(int shots,RandomGenerator rng) {
        if(shots<1||shots>1_000_000)throw new IllegalArgumentException("1..1000000 shots required");
        double[] cdf=new double[re.length]; double sum=0;
        for(int i=0;i<re.length;i++){sum+=probability(i);cdf[i]=sum;}
        checkNorm(sum); long[] counts=new long[re.length];
        for(int s=0;s<shots;s++){
            double x=rng.nextDouble()*sum; int lo=0,hi=cdf.length-1;
            while(lo<hi){int mid=(lo+hi)>>>1;if(cdf[mid]>x)hi=mid;else lo=mid+1;}
            counts[lo]++;
        }
        return counts;
    }
    /** Projective measurement of one qubit with actual state collapse. */
    public int measure(int q,RandomGenerator rng) {
        int m=mask(q);double p0=0,p1=0;
        for(int i=0;i<re.length;i++){if((i&m)==0)p0+=probability(i);else p1+=probability(i);}
        checkNorm(p0+p1);int bit=rng.nextDouble()*(p0+p1)<p0?0:1;double scale=1/Math.sqrt(bit==0?p0:p1);
        for(int i=0;i<re.length;i++){if(((i&m)==0?0:1)!=bit){re[i]=0;im[i]=0;}else{re[i]*=scale;im[i]*=scale;}}
        return bit;
    }
    private static void checkNorm(double n){if(!Double.isFinite(n)||Math.abs(n-1)>1e-8)throw new IllegalStateException("State norm drift: "+n);}
    public String basis(int index) { if(index<0||index>=re.length)throw new IllegalArgumentException("Basis index");String b=Integer.toBinaryString(index);return "0".repeat(qubits-b.length())+b; }
}
