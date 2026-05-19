package me.IMMLL.lightlevel.scan;

public record BlockLightData(int blockLight, int skyLight) {

    public int combinedMax() {
        return Math.max(blockLight, skyLight);
    }

    public boolean isValid() {
        return blockLight >= 0 && skyLight >= 0;
    }
}

