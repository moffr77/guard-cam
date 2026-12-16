package com.moffr77.guardcam;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** الدفعة ٦٦: البحث العربي بيتجاهل الهمزات والتاء المربوطة والتشكيل، ومفيش حروف إنجليزية في النصوص. */
public class Batch66Test {

    private Attempt withAddress(String addr) {
        Attempt a = new Attempt();
        a.id = "s-1";
        a.ts = 1766000000000L;
        a.type = "unlock";
        a.status = "sent";
        a.address = addr;
        return a;
    }

    @Test
    public void searchIgnoresHamzaAndTaaMarbuta() {
        Attempt a = withAddress("أحمد — شارع المدرسة");
        assertTrue("احمد يلاقي أحمد", AttemptFilter.matches(a, "احمد"));
        assertTrue("المدرسه يلاقي المدرسة", AttemptFilter.matches(a, "المدرسه"));
        assertTrue("بالهمزة الكاملة", AttemptFilter.matches(a, "أحمد"));
        assertTrue("مع التشكيل", AttemptFilter.matches(a, "أَحْمَد"));
        assertFalse("كلمة مش موجودة", AttemptFilter.matches(a, "محمود"));
        assertTrue("بحث فاضي يعرض الكل", AttemptFilter.matches(a, ""));
    }

    @Test
    public void userTextHasNoLatinLetters() {
        String[] types = {"unlock", "sim", "motion", "charger", "locate", "repeat", "shutdown", "other"};
        String[] statuses = {"sent", "sms", "failed", "pending", "weird"};
        for (String t : types) assertFalse("نوع فيه إنجليزي: " + AttemptFilter.typeLabel(t),
                AttemptFilter.typeLabel(t).matches(".*[A-Za-z].*"));
        for (String s : statuses) assertFalse("حالة فيها إنجليزي: " + AttemptFilter.statusLabel(s),
                AttemptFilter.statusLabel(s).matches(".*[A-Za-z].*"));
        Attempt a = withAddress("الجيزة");
        a.status = "sms";
        assertFalse("الملخص فيه إنجليزي: " + AttemptFilter.summary(a),
                AttemptFilter.summary(a).matches(".*[A-Za-z].*"));
    }
}
