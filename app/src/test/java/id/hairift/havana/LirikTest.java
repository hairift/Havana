package id.hairift.havana;

import static org.junit.Assert.*;
import org.junit.Test;

public class LirikTest {
    @Test public void abaikanMetadataDanWaktuTidakValid() {
        assertTrue(Lirik.baca("[ar:Uji]\n[00:60]X\n[-1:03]Y").isEmpty());
    }
    @Test public void pecahanDetik() {
        var data=Lirik.baca("[00:00.1]A\n[00:02.05]B\n[01:03.009]C");
        assertEquals("A",data.get(100L));
        assertEquals("B",data.get(2050L));
        assertEquals("C",data.get(63009L));
    }
    @Test public void ulangDanUrutkan() {
        var data=Lirik.baca("[00:08][00:02]ulang\r\n[00:05]tengah");
        assertEquals(3,data.size());
        assertNull(data.floorEntry(1999L));
        assertEquals("ulang",data.floorEntry(2000L).getValue());
        assertEquals("tengah",data.floorEntry(7999L).getValue());
        assertEquals("ulang",data.floorEntry(8000L).getValue());
    }
    @Test public void rentangWaktu() {
        for(int detik=0;detik<60;detik++) {
            String baris=String.format(java.util.Locale.ROOT,"[02:%02d.23]tes",detik);
            assertEquals(120230L+detik*1000,Lirik.baca(baris).firstKey().longValue());
        }
    }
}
