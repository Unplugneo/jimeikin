package com.wanderwildwood.jimeikin.data

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.net.URL
import javax.xml.parsers.DocumentBuilderFactory

/**
 * A speaker on the home network that can be handed a station to play: a UPnP MediaRenderer
 * (Sonos, a DLNA amplifier or television, gmediarender on a small Linux box).
 *
 * [avTransportUrl] is where play and stop are sent; [renderingControlUrl] where the volume is,
 * when the speaker offers one.
 */
data class DlnaRenderer(
    val udn: String,
    val name: String,
    val avTransportUrl: String,
    val avTransportType: String,
    val renderingControlUrl: String?,
    val renderingControlType: String?,
)

/** One answer to a search on the network: where the device describes itself. */
data class SsdpAnswer(val location: String, val searchTarget: String, val usn: String)

/**
 * The plain-text half of UPnP: finding renderers (SSDP), reading what they say about
 * themselves (the device description) and the SOAP messages that drive them. Everything here
 * is strings in and strings out, so it can be checked without a network; [DlnaCast] does the
 * sending.
 *
 * Written by hand rather than with a UPnP library: the app needs five messages, and the
 * libraries that exist bring a web server and an XML binding with them.
 */
object Upnp {

    const val SSDP_ADDRESS = "239.255.255.250"
    const val SSDP_PORT = 1900
    const val MEDIA_RENDERER = "urn:schemas-upnp-org:device:MediaRenderer:1"
    private const val AV_TRANSPORT = "urn:schemas-upnp-org:service:AVTransport:"
    private const val RENDERING_CONTROL = "urn:schemas-upnp-org:service:RenderingControl:"

    /** The search for renderers, as UPnP Device Architecture 1.1 section 1.3.2 spells it. */
    fun searchMessage(waitSeconds: Int = 2): String =
        "M-SEARCH * HTTP/1.1\r\n" +
            "HOST: $SSDP_ADDRESS:$SSDP_PORT\r\n" +
            "MAN: \"ssdp:discover\"\r\n" +
            "MX: $waitSeconds\r\n" +
            "ST: $MEDIA_RENDERER\r\n" +
            "\r\n"

    /**
     * A reply to [searchMessage]: a 200 with a LOCATION. Header names are matched without
     * regard to case, as HTTP's are; anything else (a NOTIFY, a malformed packet) is null.
     */
    fun parseSearchAnswer(text: String): SsdpAnswer? {
        val lines = text.split("\r\n", "\n")
        val status = lines.firstOrNull()?.trim() ?: return null
        if (!status.startsWith("HTTP/1.", ignoreCase = true)) return null
        if (status.split(' ').getOrNull(1) != "200") return null
        val headers = HashMap<String, String>()
        for (line in lines.drop(1)) {
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            headers[line.substring(0, colon).trim().uppercase()] = line.substring(colon + 1).trim()
        }
        val location = headers["LOCATION"]?.takeIf { it.startsWith("http://") || it.startsWith("https://") } ?: return null
        return SsdpAnswer(location, headers["ST"].orEmpty(), headers["USN"].orEmpty())
    }

    /**
     * A device description, read for the device that offers AVTransport: the root device or
     * one nested in its deviceList. Control addresses are resolved against URLBase when the
     * description has one (UPnP 1.0) and against the description's own address otherwise.
     * Null when no device in it can be told what to play.
     */
    fun parseDescription(xml: String, descriptionUrl: String): DlnaRenderer? {
        val doc = try {
            val factory = DocumentBuilderFactory.newInstance()
            factory.isNamespaceAware = true
            // A description is read from whatever answered on the network; no DOCTYPE in it is
            // followed anywhere.
            runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { factory.isExpandEntityReferences = false }
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        } catch (e: Exception) {
            return null
        }
        val root = doc.documentElement ?: return null
        val base = child(root, "URLBase")?.textContent?.trim()?.takeIf { it.isNotEmpty() } ?: descriptionUrl
        val devices = descendants(root, "device")
        for (device in devices) {
            val services = child(device, "serviceList")?.let { children(it, "service") }.orEmpty()
            val av = services.firstOrNull { text(it, "serviceType").startsWith(AV_TRANSPORT) } ?: continue
            val avControl = text(av, "controlURL").takeIf { it.isNotEmpty() } ?: continue
            val rc = services.firstOrNull { text(it, "serviceType").startsWith(RENDERING_CONTROL) }
            val rcControl = rc?.let { text(it, "controlURL") }?.takeIf { it.isNotEmpty() }
            val name = text(device, "friendlyName").ifEmpty { text(device, "modelName") }.ifEmpty { URL(descriptionUrl).host }
            return DlnaRenderer(
                udn = text(device, "UDN").ifEmpty { descriptionUrl },
                name = name,
                avTransportUrl = resolve(base, avControl) ?: continue,
                avTransportType = text(av, "serviceType"),
                renderingControlUrl = rcControl?.let { resolve(base, it) },
                renderingControlType = rc?.let { text(it, "serviceType") }?.takeIf { rcControl != null },
            )
        }
        return null
    }

    /** A control address, which may be absolute, rooted ("/upnp/control") or relative ("control"). */
    fun resolve(base: String, path: String): String? = try {
        URL(URL(base), path.trim()).toString()
    } catch (e: Exception) {
        null
    }

    /** Characters that cannot stand as they are in XML text or an attribute. */
    fun escape(s: String): String {
        val out = StringBuilder(s.length + 16)
        for (c in s) {
            when (c) {
                '&' -> out.append("&amp;")
                '<' -> out.append("&lt;")
                '>' -> out.append("&gt;")
                '"' -> out.append("&quot;")
                '\'' -> out.append("&apos;")
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    /**
     * What the speaker is told about the station: its name, and that it is a broadcast rather
     * than a track with an end. Unescaped DIDL-Lite; [setUri] escapes it once more as an argument.
     */
    fun didl(title: String, streamUrl: String): String =
        "<DIDL-Lite xmlns=\"urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/\" " +
            "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" " +
            "xmlns:upnp=\"urn:schemas-upnp-org:metadata-1-0/upnp/\">" +
            "<item id=\"1\" parentID=\"0\" restricted=\"1\">" +
            "<dc:title>${escape(title)}</dc:title>" +
            "<upnp:class>object.item.audioItem.audioBroadcast</upnp:class>" +
            "<res protocolInfo=\"http-get:*:*:*\">${escape(streamUrl)}</res>" +
            "</item></DIDL-Lite>"

    /** A SOAP request for [action] on a service of [serviceType], its arguments in order. */
    fun envelope(serviceType: String, action: String, args: List<Pair<String, String>>): String {
        val body = args.joinToString("") { (name, value) -> "<$name>${escape(value)}</$name>" }
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
            "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
            "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
            "<s:Body><u:$action xmlns:u=\"$serviceType\">$body</u:$action></s:Body></s:Envelope>"
    }

    /** The SOAPACTION header that goes with [envelope]. */
    fun soapAction(serviceType: String, action: String): String = "\"$serviceType#$action\""

    fun setUri(serviceType: String, streamUrl: String, title: String): String =
        envelope(
            serviceType, "SetAVTransportURI",
            listOf("InstanceID" to "0", "CurrentURI" to streamUrl, "CurrentURIMetaData" to didl(title, streamUrl)),
        )

    fun play(serviceType: String): String =
        envelope(serviceType, "Play", listOf("InstanceID" to "0", "Speed" to "1"))

    fun stop(serviceType: String): String =
        envelope(serviceType, "Stop", listOf("InstanceID" to "0"))

    fun getVolume(serviceType: String): String =
        envelope(serviceType, "GetVolume", listOf("InstanceID" to "0", "Channel" to "Master"))

    fun setVolume(serviceType: String, volume: Int): String =
        envelope(
            serviceType, "SetVolume",
            listOf("InstanceID" to "0", "Channel" to "Master", "DesiredVolume" to volume.coerceIn(0, 100).toString()),
        )

    /** The number in a GetVolume answer, or null. */
    fun parseVolume(xml: String): Int? =
        Regex("<(?:[A-Za-z0-9_]+:)?CurrentVolume>\\s*(\\d+)\\s*</").find(xml)?.groupValues?.get(1)?.toIntOrNull()

    private fun children(parent: Element, name: String): List<Element> {
        val out = ArrayList<Element>()
        var n: Node? = parent.firstChild
        while (n != null) {
            if (n is Element && localName(n) == name) out += n
            n = n.nextSibling
        }
        return out
    }

    private fun child(parent: Element, name: String): Element? = children(parent, name).firstOrNull()

    private fun text(parent: Element, name: String): String = child(parent, name)?.textContent?.trim().orEmpty()

    /** Every element called [name] under [root], in document order (the root device first). */
    private fun descendants(root: Element, name: String): List<Element> {
        val out = ArrayList<Element>()
        fun walk(e: Element) {
            if (localName(e) == name) out += e
            var n: Node? = e.firstChild
            while (n != null) {
                if (n is Element) walk(n)
                n = n.nextSibling
            }
        }
        walk(root)
        return out
    }

    private fun localName(e: Element): String = e.localName ?: e.nodeName.substringAfter(':')
}
