package id.openmotion.app.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

/** Keyframe: t = 0..1 relatif durasi layer. */
data class Kf(val t: Float, val v: List<Float>)

data class Layer(
    val type: String, val label: String, val start: Long, val end: Long,
    val props: Map<String, List<Kf>> = emptyMap(), val color: Long = 0xFF57E6C1, val text: String = ""
) {
    fun value(key: String, timeMs: Float, def: List<Float>): List<Float> {
        val k = props[key]?.takeIf { it.isNotEmpty() } ?: return def
        val t = ((timeMs - start) / (end - start).coerceAtLeast(1)).coerceIn(0f, 1f)
        val b = k.indexOfFirst { it.t >= t }
        if (b == -1) return k.last().v
        if (b == 0) return k.first().v
        val p = k[b - 1]; val n = k[b]
        val f = (t - p.t) / (n.t - p.t).coerceAtLeast(0.0001f)
        return p.v.indices.map { p.v[it] + (n.v.getOrElse(it) { p.v[it] } - p.v[it]) * f }
    }
}

data class Scene(val title: String, val width: Int, val height: Int, val fps: Int, val durationMs: Long, val layers: List<Layer>)

object SceneXml {
    private val types = setOf("shape", "text", "image", "video", "audio", "nullobj", "embedScene", "drawing", "camera")
    private val keys = setOf("location", "scale", "rotation", "opacity", "size")
    private fun floats(s: String?) = s?.split(",")?.mapNotNull { it.trim().toFloatOrNull() }.orEmpty()

    /** Parser streaming, tanpa batas ukuran file. Elemen yang tidak dikenal dilewati. */
    fun parse(input: InputStream): Scene {
        val x = Xml.newPullParser()
        x.setInput(input, null)
        var title = "Impor XML"; var w = 1080; var h = 1920; var fps = 30; var total = 10_000L
        var sceneSeen = false
        val layers = mutableListOf<Layer>()
        var cur: Layer? = null
        var depth = 0
        var key: String? = null
        val kfs = mutableListOf<Kf>()
        val props = mutableMapOf<String, List<Kf>>()
        var e = x.next()
        while (e != XmlPullParser.END_DOCUMENT) {
            fun a(n: String) = x.getAttributeValue(null, n)
            if (e == XmlPullParser.START_TAG) {
                val tag = x.name
                when {
                    tag == "scene" && !sceneSeen -> {
                        sceneSeen = true
                        title = a("title") ?: title
                        w = a("width")?.toIntOrNull()?.coerceAtLeast(1) ?: w
                        h = a("height")?.toIntOrNull()?.coerceAtLeast(1) ?: h
                        // fphs = frame per 100 detik pada file Alight Motion
                        fps = a("fps")?.toIntOrNull() ?: a("fphs")?.toIntOrNull()?.div(100) ?: fps
                        total = a("totalTime")?.toLongOrNull()?.coerceAtLeast(100) ?: total
                    }
                    cur == null && tag in types -> {
                        val s = a("startTime")?.toLongOrNull() ?: 0L
                        cur = Layer(tag, a("label") ?: tag, s, a("endTime")?.toLongOrNull() ?: total)
                        depth = x.depth
                        props.clear()
                    }
                    cur != null && (tag in keys || (tag == "property" && a("name") == "size")) -> {
                        key = if (tag == "property") "size" else tag
                        kfs.clear()
                        val v = floats(a("value"))
                        if (v.isNotEmpty()) kfs.add(Kf(0f, v))
                    }
                    cur != null && key != null && tag == "kf" -> {
                        val v = floats(a("v"))
                        if (v.isNotEmpty()) kfs.add(Kf(a("t")?.toFloatOrNull() ?: 0f, v))
                    }
                    cur != null && tag == "fillColor" -> a("value")?.removePrefix("#")?.toLongOrNull(16)?.let { c ->
                        cur = cur!!.copy(color = if (c <= 0xFFFFFF) c or 0xFF000000 else c)
                    }
                    cur != null && tag == "content" -> cur = cur!!.copy(text = x.nextText())
                }
            } else if (e == XmlPullParser.END_TAG) {
                if (key != null && (x.name == key || x.name == "property")) {
                    props[key!!] = kfs.sortedBy { it.t }
                    key = null
                }
                if (cur != null && x.depth == depth && x.name == cur!!.type) {
                    layers.add(cur!!.copy(props = props.toMap()))
                    cur = null
                }
            }
            e = x.next()
        }
        require(sceneSeen) { "Bukan XML preset (tag <scene> tidak ada)" }
        return Scene(title, w, h, fps, total, layers)
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun write(s: Scene): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<scene title=\"${esc(s.title)}\" width=\"${s.width}\" height=\"${s.height}\" fps=\"${s.fps}\" totalTime=\"${s.durationMs}\">\n")
        s.layers.forEach { l ->
            append("<${l.type} label=\"${esc(l.label)}\" startTime=\"${l.start}\" endTime=\"${l.end}\">\n<transform>\n")
            l.props.forEach { (k, list) ->
                if (list.size == 1) append("<$k value=\"${list[0].v.joinToString(",")}\"/>\n")
                else {
                    append("<$k>")
                    list.forEach { append("<kf t=\"${it.t}\" v=\"${it.v.joinToString(",")}\"/>") }
                    append("</$k>\n")
                }
            }
            append("</transform>\n<fillColor value=\"#%08X\"/>\n".format(l.color))
            if (l.type == "text") append("<content>${esc(l.text)}</content>\n")
            append("</${l.type}>\n")
        }
        append("</scene>\n")
    }
}
