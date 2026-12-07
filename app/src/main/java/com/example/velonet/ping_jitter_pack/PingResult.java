package com.example.velonet.ping_jitter_pack;

public class PingResult {
    public final double pingMs;
    public final double jitterMs;
    public final double packetLossPercent;
    public final int successCount;
    public final int totalCount;

    public PingResult(double pingMs, double jitterMs, double packetLossPercent, int successCount, int totalCount) {
        this.pingMs = pingMs;
        this.jitterMs = jitterMs;
        this.packetLossPercent = packetLossPercent;
        this.successCount = successCount;
        this.totalCount = totalCount;
    }
}
