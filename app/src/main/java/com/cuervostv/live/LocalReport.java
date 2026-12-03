package com.cuervostv.live;
final class LocalReport {
    private LocalReport(){}
    static String csv(String value){
        if(value==null)value="";
        value=value.replace("\r"," ").replace("\n"," ");
        String trimmed=value.trim();
        if(!trimmed.isEmpty()&&"=+-@".indexOf(trimmed.charAt(0))>=0)value="'"+value;
        return "\""+value.replace("\"","\"\"")+"\"";
    }
}
