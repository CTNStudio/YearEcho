package top.ctnstudio.yearecho.network.serverbound;


public record RocketChairInputPayload(boolean forward, boolean brake, int steer, float lookYaw, boolean vertical,
                                      boolean dismountPressed) {}
