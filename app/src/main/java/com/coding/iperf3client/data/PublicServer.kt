package com.coding.iperf3client.data

/**
 * A server that its operator keeps open to everyone. It runs one test at a time on each of its
 * [ports], so spreading out over them makes it less likely to find it busy.
 */
data class PublicServer(val location: String, val operator: String, val host: String, val ports: IntRange) {
    companion object {
        /** Checked in both directions in December 2026. */
        val all = listOf(
            PublicServer("Madrid, Spain", "HOSTKEY", "spd-essrv.hostkey.com", 5201..5209),
            PublicServer("Paris, France", "Moji", "iperf3.moji.fr", 5200..5240),
            PublicServer("London, United Kingdom", "Clouvider", "lon.speedtest.clouvider.net", 5200..5209),
            PublicServer("Amsterdam, Netherlands", "Leaseweb", "speedtest.ams1.nl.leaseweb.net", 5201..5210),
            PublicServer("Amsterdam, Netherlands", "Scaleway", "ping-ams1.online.net", 5201..5209),
            PublicServer("Frankfurt, Germany", "Leaseweb", "speedtest.fra1.de.leaseweb.net", 5201..5210),
            PublicServer("Vienna, Austria", "Alwyzon", "iperf3-vie-at.alwyzon.net", 5201..5210),
            PublicServer("Arezzo, Italy", "Aruba", "it1.speedtest.aruba.it", 5201..5201),
            PublicServer("Warsaw, Poland", "HOSTKEY", "spd-plsrv.hostkey.com", 5201..5209),
            PublicServer("Helsinki, Finland", "HOSTKEY", "spd-fisrv.hostkey.com", 5201..5209),
            PublicServer("New York, United States", "Leaseweb", "speedtest.nyc1.us.leaseweb.net", 5201..5210),
            PublicServer("Los Angeles, United States", "Clouvider", "la.speedtest.clouvider.net", 5200..5209),
            PublicServer("Montreal, Canada", "Leaseweb", "speedtest.mtl2.ca.leaseweb.net", 5201..5210),
            PublicServer("Singapore", "Leaseweb", "speedtest.sin1.sg.leaseweb.net", 5201..5210),
            PublicServer("Hong Kong", "Leaseweb", "speedtest.hkg12.hk.leaseweb.net", 5201..5210),
            PublicServer("Sydney, Australia", "Leaseweb", "speedtest.syd12.au.leaseweb.net", 5201..5210),
            PublicServer("Johannesburg, South Africa", "Mweb", "speedtest-mweb-jhb.as20011.net", 5201..5210),
        )
    }
}
