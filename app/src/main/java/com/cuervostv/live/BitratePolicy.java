package com.cuervostv.live;

/** Predictable, bounded adjustment of the video encoder only. No resolution changes. */
final class BitratePolicy {
    private int ceiling, current, bad, good;
    BitratePolicy(int ceiling) { reset(ceiling); }
    void reset(int ceiling) { this.ceiling=Math.max(1,ceiling);current=this.ceiling;bad=good=0; }
    void resetStreaks(){bad=good=0;}
    int current(){return current;}
    int observe(boolean congestion, long measured){
        if(congestion){bad++;good=0;}
        else if(measured>=current*0.80){good++;bad=0;}
        else {bad=good=0;}
        if(bad>=3){current=Math.max(ceiling/2,(int)(current*0.80));bad=good=0;}
        else if(good>=15){current=Math.min(ceiling,current+Math.max(1,ceiling/10));bad=good=0;}
        return current;
    }
}
