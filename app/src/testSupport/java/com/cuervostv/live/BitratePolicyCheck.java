package com.cuervostv.live;
public final class BitratePolicyCheck {
    static void expect(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        BitratePolicy p=new BitratePolicy(2500000);
        expect(p.observe(true,1000000)==2500000,"first congestion");
        expect(p.observe(true,1000000)==2500000,"second congestion");
        expect(p.observe(true,1000000)==2000000,"third congestion");
        for(int i=0;i<30;i++)p.observe(true,300000);
        expect(p.current()==1250000,"lower bound");
        for(int i=0;i<14;i++)p.observe(false,1250000);
        expect(p.current()==1250000,"recovery debounce");
        expect(p.observe(false,1250000)==1500000,"recovery step");
        for(int i=0;i<200;i++)p.observe(false,2500000);
        expect(p.current()==2500000,"upper bound");
        p.observe(true,10);p.observe(true,10);p.resetStreaks();p.observe(true,10);
        expect(p.current()==2500000,"reset congestion history");
        p.reset(1200000);expect(p.current()==1200000,"reset quality");
        for(int i=0;i<30;i++)p.observe(false,100);
        expect(p.current()==1200000,"low measurement without congestion");
        System.out.println("BitratePolicy: all checks passed");
    }
}
