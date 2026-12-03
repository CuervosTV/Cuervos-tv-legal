package com.cuervostv.live;
public final class PlanCatalogCheck {
    public static void main(String[] args){
        check(PlanCatalog.MONTHLY_MXN==135);
        for(int i=0;i<PlanCatalog.DESIGN_COUNT;i++){
            check(PlanCatalog.designTier(i)==(i<3?PlanCatalog.Tier.FREE:PlanCatalog.Tier.PRO));
            check(PlanCatalog.Access.beta().allows(PlanCatalog.designTier(i)));
        }
        for(PlanCatalog.Feature f:PlanCatalog.Feature.values()){
            check(PlanCatalog.Access.beta().allows(f.tier));
            check(PlanCatalog.Access.free().allows(f.tier)==(f.tier==PlanCatalog.Tier.FREE));
        }
        check(PlanCatalog.Access.free().allows(PlanCatalog.Feature.SAFETY.tier));
        check(PlanCatalog.freeDesign(11)==0);check(PlanCatalog.freeDesign(2)==2);check(PlanCatalog.freeDesign(-1)==0);check(PlanCatalog.freeQuality(2)==1);check(PlanCatalog.freeQuality(-1)==0);check(!PlanCatalog.Access.free().allows(PlanCatalog.Feature.HIGHLIGHT_SUMMARY.tier));
        System.out.println("PlanCatalog: all checks passed");
    }
    static void check(boolean b){if(!b)throw new AssertionError("Plan catalog");}
}
