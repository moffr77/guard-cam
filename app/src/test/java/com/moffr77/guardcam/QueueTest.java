package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class QueueTest {

    @Test
    public void backoffGrowsAndCaps() {
        assertEquals("أول محاولة بعد ٣٠ ثانية", 30000L, Queue.backoffMs(1));
        assertEquals(120000L, Queue.backoffMs(2));
        assertEquals(480000L, Queue.backoffMs(3));
        assertEquals(1800000L, Queue.backoffMs(4));
        assertEquals(7200000L, Queue.backoffMs(5));
        assertEquals(21600000L, Queue.backoffMs(6));
        assertEquals("بعد كده ثابت على ٦ ساعات", 21600000L, Queue.backoffMs(7));
        assertEquals(21600000L, Queue.backoffMs(50));
    }

    @Test
    public void failureMovesAttemptToWaiting() {
        Attempt a = new Attempt();
        a.status = "pending";
        Queue.applyFailure(a, "لا يوجد اتصال", 1000L);
        assertEquals("failed", a.status);
        assertEquals(1, a.retries);
        assertEquals(1000L + 30000L, a.nextAt);
        assertEquals("لا يوجد اتصال", a.error);
        Queue.applyFailure(a, "لا يوجد اتصال", 40000L);
        assertEquals(2, a.retries);
        assertEquals(40000L + 120000L, a.nextAt);
    }

    @Test
    public void dueOnlyWhenTimeComes() {
        Attempt a = new Attempt();
        a.status = "failed";
        a.nextAt = 5000L;
        assertFalse("لسه مش وقته", Queue.isDue(a, 4000L));
        assertTrue("وقته جه", Queue.isDue(a, 5000L));
        a.status = "sent";
        assertFalse("اللي اتبعت مش بيدخل الطابور", Queue.isDue(a, 9000L));
        assertFalse(Queue.isPending(a));
    }

    @Test
    public void successClearsQueueState() {
        Attempt a = new Attempt();
        a.status = "failed";
        a.retries = 3;
        a.nextAt = 999999L;
        a.error = "خطأ";
        Queue.applySuccess(a);
        assertEquals("sent", a.status);
        assertEquals(0L, a.nextAt);
        assertEquals("", a.error);
        assertFalse(Queue.isPending(a));
    }

    @Test
    public void statusTextIsClear() {
        Attempt a = new Attempt();
        a.status = "pending";
        assertTrue(Queue.statusText(a).contains("هيتبعت أول ما النت يرجع"));
        a.status = "failed";
        a.retries = 2;
        // الأرقام عربية في كل النصوص، فممنوع «2» اللاتينية
        assertTrue(Queue.statusText(a).contains("محاولة ٢"));
        assertFalse("ممنوع أرقام لاتينية", Queue.statusText(a).matches(".*[0-9].*"));
        a.status = "sent";
        assertEquals("تم الإرسال", Queue.statusText(a));
    }
}
