package com.cuervostv.live;
public final class LocalReportCheck {
    public static void main(String[] args){
        check(LocalReport.csv("A,B").equals("\"A,B\""));
        check(LocalReport.csv("A\"B").equals("\"A\"\"B\""));
        check(LocalReport.csv("=1+1").equals("\"'=1+1\""));
        check(LocalReport.csv(" \t@SUM(1)").startsWith("\"'"));
        check(LocalReport.csv("A\r\nB").equals("\"A  B\""));
        System.out.println("LocalReport: all checks passed");
    }
    static void check(boolean b){if(!b)throw new AssertionError("CSV encoding");}
}
