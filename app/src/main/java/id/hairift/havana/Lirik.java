package id.hairift.havana;

import java.util.*;
import java.util.regex.*;

final class Lirik {
    private static final Pattern WAKTU=Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
    static NavigableMap<Long,String> baca(String sumber) {
        var hasil=new TreeMap<Long,String>();
        for(String baris:sumber.split("\\r?\\n")) {
            Matcher cocok=WAKTU.matcher(baris);
            String teks=cocok.replaceAll("").trim();
            cocok.reset();
            while(cocok.find()) {
                int detik=Integer.parseInt(cocok.group(2));
                if(detik>=60) continue;
                long menit=Long.parseLong(cocok.group(1));
                String pecahan=Objects.toString(cocok.group(3),"")+"000";
                hasil.put((menit*60+detik)*1000+Integer.parseInt(pecahan.substring(0,3)),teks);
            }
        }
        return hasil;
    }
}
