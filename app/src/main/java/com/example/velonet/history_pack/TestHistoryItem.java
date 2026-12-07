package com.example.velonet.history_pack;

public class TestHistoryItem {
    public long id;
    public long timestamp;
    public String networkType;
    public String serverName;
    public double pingMs;
    public double jitterMs;
    public double packetLossPct;
    public double downloadMbps;
    public double uploadMbps;

    public TestHistoryItem(
            long id,
            long timestamp,
            String networkType,
            String serverName,
            double pingMs,
            double jitterMs,
            double packetLossPct,
            double downloadMbps,
            double uploadMbps
    ) {
        this.id = id;
        this.timestamp = timestamp;
        this.networkType = networkType;
        this.serverName = serverName;
        this.pingMs = pingMs;
        this.jitterMs = jitterMs;
        this.packetLossPct = packetLossPct;
        this.downloadMbps = downloadMbps;
        this.uploadMbps = uploadMbps;
    }
}
