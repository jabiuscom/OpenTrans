package com.jabius.autotrans;

final class SourceLanguage {
    private String last="";

    String detect(String tag,String text) {
        String code=tag==null ? "" : tag.replace("<|","").replace("|>","");
        if (code.equals("yue")) code="zh";
        boolean kana=false,hangul=false,han=false,latin=false;
        for (int i=0;i<text.length();i++) {
            char c=text.charAt(i);
            kana |= c>='ぁ' && c<='ヿ';
            hangul |= c>='가' && c<='힣';
            han |= c>='一' && c<='鿿';
            latin |= c>='A' && c<='Z' || c>='a' && c<='z';
        }
        if (kana) last="ja";
        else if (hangul) last="ko";
        else if (han) {
            if (code.equals("ja") || (last.equals("ja") && text.length()<=3)) last="ja";
            else last="zh";
        } else if (latin) {
            if (last.isEmpty() || code.equals("en") || text.length()>4) last="en";
        }
        return last;
    }
}
