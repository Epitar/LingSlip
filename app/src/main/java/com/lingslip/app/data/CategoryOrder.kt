package com.lingslip.app.data

/**
 * 中药分类的教材大纲顺序。
 *
 * 数据里的分类格式有两种：「大类」与「大类·子类」。
 * 这里只负责排序与展示，不做任何数据修改。
 */
object CategoryOrder {

    private val MAJOR = listOf(
        "解表药",
        "清热药",
        "泻下药",
        "祛风湿药",
        "化湿药",
        "利水渗湿药",
        "温里药",
        "理气药",
        "消食药",
        "驱虫药",
        "止血药",
        "活血化瘀药",
        "化痰止咳平喘药",
        "安神药",
        "平肝息风药",
        "开窍药",
        "补虚药",
        "收涩药",
        "涌吐药",
        "攻毒杀虫止痒药",
        "拔毒化腐生肌药"
    )

    private val MINOR = mapOf(
        "解表药" to listOf("发散风寒药", "发散风热药"),
        "清热药" to listOf("清热泻火药", "清热燥湿药", "清热解毒药", "清热凉血药", "清虚热药", "清热解暑药"),
        "泻下药" to listOf("攻下药", "润下药", "峻下逐水药"),
        "祛风湿药" to listOf("祛风寒湿药", "祛风湿热药", "祛风湿强筋骨药"),
        "利水渗湿药" to listOf("利水消肿药", "利尿通淋药", "利湿退黄药"),
        "止血药" to listOf("凉血止血药", "化瘀止血药", "收敛止血药", "温经止血药"),
        "活血化瘀药" to listOf("活血止痛药", "活血调经药", "活血疗伤药", "破血消癥药"),
        "化痰止咳平喘药" to listOf("温化寒痰药", "清化热痰药", "止咳平喘药"),
        "安神药" to listOf("重镇安神药", "养心安神药"),
        "平肝息风药" to listOf("平抑肝阳药", "息风止痉药"),
        "补虚药" to listOf("补气药", "补阳药", "补血药", "补阴药"),
        "收涩药" to listOf("固表止汗药", "敛肺涩肠药", "固精缩尿止带药")
    )

    fun majorOf(category: String): String = category.substringBefore('·').trim()

    fun minorOf(category: String): String =
        if (category.contains('·')) category.substringAfter('·').trim() else ""

    fun display(category: String): String {
        val major = majorOf(category)
        val minor = minorOf(category)
        return if (minor.isBlank()) major else "$major • $minor"
    }

    fun sorted(options: List<String>): List<String> = options
        .filter { it.isNotBlank() }
        .distinct()
        .sortedWith(
            compareBy<String>(
                { indexMajor(it) },
                { indexMinor(it) },
                { it }
            )
        )

    private fun indexMajor(category: String): Int =
        MAJOR.indexOf(majorOf(category)).let { if (it < 0) MAJOR.size else it }

    private fun indexMinor(category: String): Int {
        val minor = minorOf(category)
        if (minor.isBlank()) return -1
        val order = MINOR[majorOf(category)] ?: return 100
        return order.indexOf(minor).let { if (it < 0) 100 else it }
    }
}
