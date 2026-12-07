package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class CatalogLayerTest {

    private val catalog = Catalog(
        herbs = listOf(
            Herb("黄芪", "huang qi", "补虚药·补气药"),
            Herb("附子", "fu zi", "温里药")
        ),
        meridians = listOf(Meridian("手太阴肺经", listOf("中府", "云门"))),
        decoctions = listOf("先煎", "后下"),
        units = listOf("g", "ml")
    )

    @Test
    fun `builtin herb uses override alias dose and decoction`() {
        val override = CatalogOverrideEntity(
            kind = "herb",
            name = "黄芪",
            alias = "绵黄芪",
            defaultDose = "30",
            decoction = "后下"
        )
        val herbs = CatalogLayer.herbs(catalog, listOf(override), emptyList())
        val herb = herbs.first { it.name == "黄芪" }
        assertEquals("绵黄芪", herb.alias)
        assertEquals("30", herb.defaultDose)
        assertEquals("后下", herb.defaultDecoction)
        assertTrue(herb.builtin)
        assertFalse(herb.hidden)

        val plain = CatalogLayer.herbs(catalog, emptyList(), emptyList()).first { it.name == "黄芪" }
        // 未配置默认剂量时必须为空，录入面板不应自动带出 "10"。
        assertEquals("", plain.defaultDose)
        assertEquals("", plain.defaultDecoction)
    }

    @Test
    fun `blank or other category falls back to builtin`() {
        val dirty = listOf(
            CatalogOverrideEntity(kind = "herb", name = "黄芪", category = ""),
            CatalogOverrideEntity(kind = "herb", name = "附子", category = "其他")
        )
        val herbs = CatalogLayer.herbs(catalog, dirty, emptyList())
        assertEquals("补虚药·补气药", herbs.first { it.name == "黄芪" }.category)
        assertEquals("温里药", herbs.first { it.name == "附子" }.category)
    }

    @Test
    fun `override category applies to herb and acupoint`() {
        val herbOverride = CatalogOverrideEntity(kind = "herb", name = "附子", category = "温阳药")
        val herb = CatalogLayer.herbs(catalog, listOf(herbOverride), emptyList())
            .first { it.name == "附子" }
        assertEquals("温阳药", herb.category)

        val pointOverride = CatalogOverrideEntity(kind = "acupoint", name = "中府", category = "肺经要穴")
        val point = CatalogLayer.points(catalog, listOf(pointOverride), emptyList())
            .first { it.name == "中府" }
        assertEquals("肺经要穴", point.meridian)
    }

    @Test
    fun `hidden builtin stays in list but flagged`() {
        val override = CatalogOverrideEntity(kind = "herb", name = "附子", hidden = true)
        val herbs = CatalogLayer.herbs(catalog, listOf(override), emptyList())
        assertTrue(herbs.first { it.name == "附子" }.hidden)
    }

    @Test
    fun `custom entries merge after builtin and support alias search`() {
        val custom = listOf(CustomHerbEntity(name = "金线莲", category = "自定义"))
        val override = CatalogOverrideEntity(kind = "herb", name = "金线莲", alias = "鸟人参")
        val herbs = CatalogLayer.herbs(catalog, listOf(override), custom)
        val entry = herbs.first { it.name == "金线莲" }
        assertFalse(entry.builtin)
        assertTrue(CatalogLayer.matches(entry.name, entry.alias, "鸟人"))
        assertTrue(CatalogLayer.matches("黄芪", "", "huang", "huang qi"))
    }

    @Test
    fun `points units and decoctions merge overrides`() {
        val points = CatalogLayer.points(
            catalog,
            listOf(CatalogOverrideEntity(kind = "acupoint", name = "中府", alias = "肺募", hidden = true)),
            listOf(CustomAcupointEntity(name = "阿是穴", meridian = "经外奇穴"))
        )
        val zhongfu = points.first { it.name == "中府" }
        assertEquals("肺募", zhongfu.alias)
        assertTrue(zhongfu.hidden)
        assertFalse(points.first { it.name == "阿是穴" }.builtin)

        val units = CatalogLayer.units(catalog, emptyList(), listOf(CustomUnitEntity(name = "枚")))
        assertEquals(listOf("g", "ml", "枚"), units.map { it.name })

        val decoctions = CatalogLayer.decoctions(
            catalog,
            listOf(CatalogOverrideEntity(kind = "decoction", name = "先煎", alias = "先煮")),
            emptyList()
        )
        assertEquals("先煮", decoctions.first { it.name == "先煎" }.alias)
    }

    @Test
    fun `western presets come from builtin library and overrides`() {
        val withWestern = catalog.copy(
            western = listOf(
                WesternMed(
                    name = "阿莫西林",
                    form = "胶囊",
                    spec = "0.25g",
                    amount = "1盒",
                    initials = "amxl",
                    category = "抗感染"
                )
            )
        )
        val plain = CatalogLayer.western(withWestern, emptyList(), emptyList())
            .first { it.name == "阿莫西林" }
        // 西药与中药不同：默认直接带出内置库的剂型/规格/数量。
        assertEquals("胶囊", plain.form)
        assertEquals("胶囊", plain.defaultForm)
        assertEquals("0.25g", plain.defaultSpec)
        assertEquals("1盒", plain.defaultAmount)

        val override = CatalogOverrideEntity(
            kind = "western",
            name = "阿莫西林",
            form = "片剂",
            spec = "0.5g",
            amount = "2盒"
        )
        val configured = CatalogLayer.western(withWestern, listOf(override), emptyList())
            .first { it.name == "阿莫西林" }
        assertEquals("片剂", configured.defaultForm)
        assertEquals("0.5g", configured.defaultSpec)
        assertEquals("2盒", configured.defaultAmount)
    }

    @Test
    fun `date only normalization zeroes clock but keeps full timestamps`() {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).parse("2026-11-07 15:42")!!.time
        val normalized = VisitTimes.normalize(stamp, "yyyy-MM-dd")
        assertEquals("2026-11-07 00:00", VisitTimes.format(normalized, "yyyy-MM-dd HH:mm"))
        assertEquals(stamp, VisitTimes.normalize(stamp, "yyyy-MM-dd HH:mm"))
    }

    @Test
    fun `bundled herb catalog covers textbook scale without duplicates`() {
        val file = File("src/main/assets/catalog/herbs.json")
        val text = file.readText(Charsets.UTF_8)
        val names = Regex("\"name\"\\s*:\\s*\"([^\"]+)\"")
            .findAll(text).map { it.groupValues[1] }.toSet()
        val categories = Regex("\"category\"\\s*:\\s*\"([^\"]+)\"")
            .findAll(text).map { it.groupValues[1] }.toSet()
        val nameList = Regex("\"name\"\\s*:\\s*\"([^\"]+)\"")
            .findAll(text).map { it.groupValues[1] }.toList()
        val duplicates = nameList.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
        assertTrue("药名不应重复：$duplicates", duplicates.isEmpty())
        assertTrue("药味数应不少于 520，实际 ${names.size}", names.size >= 520)
        assertTrue("功效分类应不少于 40，实际 ${categories.size}", categories.size >= 40)
        listOf("麻黄", "桂枝", "黄芪", "附子", "当归", "金银花", "茯苓", "陈皮", "甘草").forEach {
            assertTrue("缺少高频药味 $it", it in names)
        }
    }

    @Test
    fun herbEntries_carryAliasTagsFromDatabase() {
        val catalog = Catalog(herbs = listOf(Herb(name = "肉桂", pinyin = "rou gui", initials = "rg", category = "温里药")), meridians = emptyList(), decoctions = emptyList(), units = emptyList())
        val entries = CatalogLayer.herbs(catalog, emptyList(), emptyList(), mapOf("肉桂" to listOf("企边桂", "桂皮")))
        val entry = entries.first { it.name == "肉桂" }
        assertEquals(listOf("企边桂", "桂皮"), entry.aliases)
    }
}
