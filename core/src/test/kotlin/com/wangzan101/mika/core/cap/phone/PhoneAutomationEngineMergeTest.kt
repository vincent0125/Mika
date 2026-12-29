package com.wangzan101.mika.core.cap.phone

import org.junit.Assert.assertEquals
import org.junit.Test

/** 文本收集两屏合并:同一条气泡的「已读」/ 时间两屏顺序不同时,内容行对得上就不重复接。 */
class PhoneAutomationEngineMergeTest {
    private fun content(xs: List<String>) = xs.map { it.replace("​", "").trim() }.filter { it.length > 2 && !Regex("""\d{1,2}:\d{2}""").matches(it) }

    // 第一屏:最下面那条「明天下午有位子吗」的「已读」排在时间后面
    private val first = listOf("12/17(三)", "想订两位", "​", "已读", "9:25", "好的帮您保留", "​", "已读", "11:01", "明天下午有位子吗", "​", "已读", "13:51")
    // 第二屏:往下滚了一点,同一条的「已读」被排到了内容前面
    private val second = listOf("好的帮您保留", "​", "已读", "11:01", "已读", "明天下午有位子吗", "​", "13:51", "12/18(四)", "三点可以吗", "​", "16:31")

    @Test fun statusLinesInADifferentOrderDoNotDoubleTheChat() {
        val merged = PhoneAutomationEngine.appendPage(first, second)
        assertEquals(listOf("12/17(三)", "想订两位", "好的帮您保留", "明天下午有位子吗", "12/18(四)", "三点可以吗"), content(merged))
    }

    @Test fun prependIsSymmetric() {
        assertEquals(content(PhoneAutomationEngine.appendPage(first, second)), content(PhoneAutomationEngine.prependPage(second, first)))
    }

    /** 「好的」看着像状态行,但上一屏没有:是新消息,不能丢。 */
    @Test fun aNewShortMessageAfterTheOverlapIsKept() {
        val a = listOf("明天几点开会", "下午三点可以吗", "已读", "16:31")
        val b = listOf("明天几点开会", "下午三点可以吗", "16:31", "已读", "好的", "16:32", "那到时候见")
        assertEquals(a + listOf("好的", "16:32", "那到时候见"), PhoneAutomationEngine.appendPage(a, b))
        val older = listOf("那就这样", "嗯", "明天几点开会", "已读", "下午三点可以吗", "16:31")
        val newer = listOf("明天几点开会", "下午三点可以吗", "已读", "16:31", "再见啦")
        assertEquals(listOf("那就这样", "嗯") + newer, PhoneAutomationEngine.prependPage(newer, older))
    }

    @Test fun exactOverlapAndSingleLineMatchUnchanged() {
        assertEquals(listOf("a1", "b1", "c1", "d1"), PhoneAutomationEngine.appendPage(listOf("a1", "b1", "c1"), listOf("b1", "c1", "d1")))
        val acc = listOf("第一条消息", "已读", "第二条消息", "9:01")
        val page = listOf("第二条消息", "已读", "第三条消息")
        assertEquals("只有 1 行内容相同不算重叠,照旧整段接", acc + page, PhoneAutomationEngine.appendPage(acc, page))
    }

    // 顶端大标题栏展开把列表往下推:这一屏 = 上一屏少最后一行,画面没往前
    private val contacts = listOf("王小明", "李大华", "张美玲", "陈志强", "林雅婷", "黄俊杰")

    @Test fun aScreenThatIsPartOfWhatWasReadAddsNothing() {
        val pushedDown = contacts.dropLast(1)
        assertEquals(contacts, PhoneAutomationEngine.appendPage(contacts, pushedDown))
        assertEquals(contacts, PhoneAutomationEngine.prependPage(contacts, contacts.drop(1)))
        // 接着真的往前了:照常接上新的
        assertEquals(contacts + "赵子龙", PhoneAutomationEngine.appendPage(PhoneAutomationEngine.appendPage(contacts, pushedDown), contacts.takeLast(3) + "赵子龙"))
    }

    @Test fun shortOrOutOfOrderScreensAreNotTreatedAsStalled() {
        val two = listOf("王小明", "李大华")
        assertEquals("不到 3 行不认", contacts + two, PhoneAutomationEngine.appendPage(contacts, two))
        val reordered = listOf("李大华", "王小明", "张美玲")
        assertEquals("不是连续的一段不认", contacts + reordered, PhoneAutomationEngine.appendPage(contacts, reordered))
    }

    /** 新一屏跟很早以前的某段一样(不在上一屏范围):是新消息,照接。 */
    @Test fun aScreenMatchingAnOldSegmentFarBackIsStillNew() {
        val early = listOf("好的收到", "9:01", "明天见吧", "9:02", "路上小心", "9:03")
        val middle = (1..10).map { "第${it}条消息" }
        val acc = early + middle
        assertEquals(acc + early, PhoneAutomationEngine.appendPage(acc, early))
        val newerFirst = middle + early
        assertEquals(early + newerFirst, PhoneAutomationEngine.prependPage(newerFirst, early))
    }

    /** 只有状态行的 3 行(已读 / 时间)不认。 */
    @Test fun threeStatusLinesAreNotTreatedAsStalled() {
        val acc = contacts.take(3) + listOf("已读", "9:01", "10:01", "王小五")
        val page = listOf("已读", "9:01", "10:01")
        assertEquals(acc + page, PhoneAutomationEngine.appendPage(acc, page))
    }
}
