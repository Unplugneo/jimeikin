package com.wanderwildwood.jimeikin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

class UpnpTest {

    // Shaped like gmediarender's answer and description, with made-up names and addresses.
    private val answer = "HTTP/1.1 200 OK\r\n" +
        "Cache-Control: max-age=1800\r\n" +
        "location: http://192.168.1.20:49494/description.xml\r\n" +
        "Ext:\r\n" +
        "Server: Linux/6.1 UPnP/1.0 GMediaRender/0.0.9\r\n" +
        "st: urn:schemas-upnp-org:device:MediaRenderer:1\r\n" +
        "USN: uuid:0000-aaaa::urn:schemas-upnp-org:device:MediaRenderer:1\r\n" +
        "\r\n"

    private fun service(type: String, control: String) =
        "<service><serviceType>$type</serviceType><serviceId>x</serviceId><SCPDURL>/scpd.xml</SCPDURL>" +
            "<controlURL>$control</controlURL><eventSubURL>/event</eventSubURL></service>"

    private val description = """<?xml version="1.0" encoding="utf-8"?>
        <root xmlns="urn:schemas-upnp-org:device-1-0">
          <specVersion><major>1</major><minor>0</minor></specVersion>
          <device>
            <deviceType>urn:schemas-upnp-org:device:MediaRenderer:1</deviceType>
            <friendlyName>Kitchen Speaker</friendlyName>
            <modelName>GMediaRender</modelName>
            <UDN>uuid:0000-aaaa</UDN>
            <serviceList>
              ${service("urn:schemas-upnp-org:service:ConnectionManager:1", "/upnp/control/connmgr1")}
              ${service("urn:schemas-upnp-org:service:AVTransport:1", "/upnp/control/rendertransport1")}
              ${service("urn:schemas-upnp-org:service:RenderingControl:1", "/upnp/control/rendercontrol1")}
            </serviceList>
          </device>
        </root>"""

    @Test
    fun aSearchAnswerIsReadWhateverTheCaseOfItsHeaders() {
        val a = Upnp.parseSearchAnswer(answer)!!
        assertEquals("http://192.168.1.20:49494/description.xml", a.location)
        assertEquals(Upnp.MEDIA_RENDERER, a.searchTarget)
        assertTrue(a.usn.startsWith("uuid:0000-aaaa"))
    }

    @Test
    fun anythingButAnAnswerWithALocationIsNothing() {
        assertNull(Upnp.parseSearchAnswer("NOTIFY * HTTP/1.1\r\nLOCATION: http://192.168.1.9/d.xml\r\n\r\n"))
        assertNull(Upnp.parseSearchAnswer("HTTP/1.1 404 Not Found\r\nLOCATION: http://192.168.1.9/d.xml\r\n\r\n"))
        assertNull(Upnp.parseSearchAnswer("HTTP/1.1 200 OK\r\nST: x\r\n\r\n"))
        assertNull(Upnp.parseSearchAnswer("HTTP/1.1 200 OK\r\nLOCATION: file:///etc/passwd\r\n\r\n"))
        assertNull(Upnp.parseSearchAnswer(""))
    }

    @Test
    fun theSearchIsAStandardMSearchForRenderers() {
        val m = Upnp.searchMessage()
        assertTrue(m.startsWith("M-SEARCH * HTTP/1.1\r\n"))
        assertTrue(m.contains("HOST: 239.255.255.250:1900\r\n"))
        assertTrue(m.contains("MAN: \"ssdp:discover\"\r\n"))
        assertTrue(m.contains("MX: 2\r\n"))
        assertTrue(m.contains("ST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n"))
        assertTrue(m.endsWith("\r\n\r\n"))
    }

    @Test
    fun controlAddressesAreResolvedAgainstTheDescription() {
        val r = Upnp.parseDescription(description, "http://192.168.1.20:49494/description.xml")!!
        assertEquals("Kitchen Speaker", r.name)
        assertEquals("uuid:0000-aaaa", r.udn)
        assertEquals("http://192.168.1.20:49494/upnp/control/rendertransport1", r.avTransportUrl)
        assertEquals("urn:schemas-upnp-org:service:AVTransport:1", r.avTransportType)
        assertEquals("http://192.168.1.20:49494/upnp/control/rendercontrol1", r.renderingControlUrl)
        assertEquals("urn:schemas-upnp-org:service:RenderingControl:1", r.renderingControlType)
    }

    @Test
    fun urlBaseWinsOverTheDescriptionsAddress() {
        val withBase = description.replace("<specVersion>", "<URLBase>http://192.168.1.30:1400/</URLBase><specVersion>")
            .replace("/upnp/control/rendertransport1", "MediaRenderer/AVTransport/Control")
        val r = Upnp.parseDescription(withBase, "http://192.168.1.20:49494/sub/description.xml")!!
        assertEquals("http://192.168.1.30:1400/MediaRenderer/AVTransport/Control", r.avTransportUrl)
    }

    @Test
    fun aRelativeAddressIsResolvedBesideTheDescription() {
        assertEquals("http://10.0.0.5:8080/dev/ctl", Upnp.resolve("http://10.0.0.5:8080/dev/desc.xml", "ctl"))
        assertEquals("http://10.0.0.6/abs", Upnp.resolve("http://10.0.0.5:8080/dev/desc.xml", "http://10.0.0.6/abs"))
    }

    @Test
    fun theRendererMayBeANestedDevice() {
        // A Sonos-shaped description: the root is the player, the renderer is one of its devices.
        val nested = """<?xml version="1.0"?>
            <root xmlns="urn:schemas-upnp-org:device-1-0">
              <device>
                <deviceType>urn:schemas-upnp-org:device:ZonePlayer:1</deviceType>
                <friendlyName>192.168.1.40 - Living Room</friendlyName>
                <UDN>uuid:RINCON_0000</UDN>
                <serviceList>${service("urn:schemas-upnp-org:service:AlarmClock:1", "/AlarmClock/Control")}</serviceList>
                <deviceList>
                  <device>
                    <deviceType>urn:schemas-upnp-org:device:MediaRenderer:1</deviceType>
                    <friendlyName>Living Room - Media Renderer</friendlyName>
                    <UDN>uuid:RINCON_0000_MR</UDN>
                    <serviceList>
                      ${service("urn:schemas-upnp-org:service:RenderingControl:1", "/MediaRenderer/RenderingControl/Control")}
                      ${service("urn:schemas-upnp-org:service:AVTransport:1", "/MediaRenderer/AVTransport/Control")}
                    </serviceList>
                  </device>
                </deviceList>
              </device>
            </root>"""
        val r = Upnp.parseDescription(nested, "http://192.168.1.40:1400/xml/device_description.xml")!!
        assertEquals("Living Room - Media Renderer", r.name)
        assertEquals("http://192.168.1.40:1400/MediaRenderer/AVTransport/Control", r.avTransportUrl)
        assertEquals("http://192.168.1.40:1400/MediaRenderer/RenderingControl/Control", r.renderingControlUrl)
    }

    @Test
    fun aDeviceThatCannotBeToldWhatToPlayIsNothing() {
        val noTransport = description.replace("urn:schemas-upnp-org:service:AVTransport:1", "urn:schemas-upnp-org:service:Other:1")
        assertNull(Upnp.parseDescription(noTransport, "http://192.168.1.20/d.xml"))
        assertNull(Upnp.parseDescription("<html>not xml", "http://192.168.1.20/d.xml"))
    }

    @Test
    fun aRendererWithoutVolumeStillPlays() {
        val noVolume = description.replace("urn:schemas-upnp-org:service:RenderingControl:1", "urn:schemas-upnp-org:service:Other:1")
        val r = Upnp.parseDescription(noVolume, "http://192.168.1.20/d.xml")!!
        assertNull(r.renderingControlUrl)
        assertNull(r.renderingControlType)
    }

    private fun parse(xml: String): Element {
        val f = DocumentBuilderFactory.newInstance()
        f.isNamespaceAware = true
        return f.newDocumentBuilder().parse(xml.byteInputStream()).documentElement
    }

    private fun firstText(root: Element, local: String): String {
        val nodes = root.getElementsByTagNameNS("*", local)
        return nodes.item(0).textContent
    }

    @Test
    fun theTitleAndAddressAreEscapedAndTheMetadataSurvivesTheTrip() {
        val title = "Rock & Roll <Live> \"Radio\" Ada's"
        val url = "http://stream.example.org/live?a=1&b=2"
        val type = "urn:schemas-upnp-org:service:AVTransport:1"
        val body = Upnp.setUri(type, url, title)
        // Well-formed, with the arguments in the order the service lists them.
        val envelope = parse(body)
        assertEquals("0", firstText(envelope, "InstanceID"))
        assertEquals(url, firstText(envelope, "CurrentURI"))
        assertTrue(body.indexOf("<InstanceID>") < body.indexOf("<CurrentURI>"))
        assertTrue(body.indexOf("<CurrentURI>") < body.indexOf("<CurrentURIMetaData>"))
        assertTrue(body.contains("<u:SetAVTransportURI xmlns:u=\"$type\">"))
        // The metadata is DIDL-Lite carried as text: one unescape gives it back whole.
        val didl = firstText(envelope, "CurrentURIMetaData")
        assertEquals(Upnp.didl(title, url), didl)
        val item = parse(didl)
        assertEquals(title, firstText(item, "title"))
        assertEquals("object.item.audioItem.audioBroadcast", firstText(item, "class"))
        assertEquals(url, firstText(item, "res"))
        assertTrue(body.contains("Rock &amp;amp; Roll &amp;lt;Live&amp;gt;"))
    }

    @Test
    fun playStopAndVolumeAreTheStandardActions() {
        val av = "urn:schemas-upnp-org:service:AVTransport:1"
        val rc = "urn:schemas-upnp-org:service:RenderingControl:1"
        val play = parse(Upnp.play(av))
        assertEquals("1", firstText(play, "Speed"))
        assertEquals("0", firstText(parse(Upnp.stop(av)), "InstanceID"))
        assertEquals("\"$av#Play\"", Upnp.soapAction(av, "Play"))
        val vol = parse(Upnp.setVolume(rc, 140))
        assertEquals("Master", firstText(vol, "Channel"))
        assertEquals("100", firstText(vol, "DesiredVolume"))
        assertEquals("0", firstText(parse(Upnp.setVolume(rc, -3)), "DesiredVolume"))
    }

    @Test
    fun theVolumeIsReadFromTheAnswer() {
        val answer = "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\"><s:Body>" +
            "<u:GetVolumeResponse xmlns:u=\"urn:schemas-upnp-org:service:RenderingControl:1\">" +
            "<CurrentVolume>35</CurrentVolume></u:GetVolumeResponse></s:Body></s:Envelope>"
        assertEquals(35, Upnp.parseVolume(answer))
        assertNull(Upnp.parseVolume("<nothing/>"))
    }
}
