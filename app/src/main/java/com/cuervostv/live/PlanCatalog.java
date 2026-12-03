package com.cuervostv.live;
/** Proposed catalog. Beta access is explicit; no billing, purchase tokens or local paid entitlement. */
final class PlanCatalog {
    static final int MONTHLY_MXN = 135;
    static final int DESIGN_COUNT = 12;
    enum Tier { FREE, PRO }
    enum Feature {
        STREAM_720(Tier.FREE), RECORD_MP4(Tier.FREE), CLOCK(Tier.FREE),
        SAFETY(Tier.FREE), LIBRARY(Tier.FREE), TEAM_LOGOS(Tier.FREE),
        FULL_HD(Tier.PRO), INSTANT_REPLAY(Tier.PRO), SAVED_REPLAY(Tier.PRO), HIGHLIGHT_SUMMARY(Tier.PRO), PREMIUM_GRAPHICS(Tier.PRO),
        ADVANCED_STYLE(Tier.PRO), CUSTOM_WATERMARK(Tier.PRO), ADVANCED_STATS(Tier.PRO),
        SPONSOR_ROTATION(Tier.PRO), EXTRA_PRESETS(Tier.PRO), CSV_EXPORT(Tier.PRO);
        final Tier tier;
        Feature(Tier tier){this.tier=tier;}
    }
    static Tier designTier(int index){
        if(index<0||index>=DESIGN_COUNT)throw new IllegalArgumentException("Design index");
        return index<3?Tier.FREE:Tier.PRO;
    }
    static int freeDesign(int index){return index>=0&&index<3?index:0;}
    static int freeQuality(int index){return Math.max(0,Math.min(1,index));}
    static final class Access {
        private final boolean beta;
        private Access(boolean beta){this.beta=beta;}
        static Access beta(){return new Access(true);}
        static Access free(){return new Access(false);}
        boolean allows(Tier tier){return tier==Tier.FREE||beta;}
    }
}
