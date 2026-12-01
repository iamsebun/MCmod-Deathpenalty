package com.example.deathpenalty.logic;

/**
 * HUD 的纯计算部分（不依赖客户端类，GameTest 可直接断言）。
 *
 * <p>坐标约定：{@code x} 为 HUD 文本的水平中心，{@code y} 为文本顶边；
 * 偏移量为像素，{@code xOffset} 正数向右，{@code yOffset} 正数向下（与屏幕坐标系一致，
 * 所以负数是往上抬，符合手感）。
 */
public final class HudLayout {
    /** 默认位置：屏幕水平居中、物品栏正上方。 */
    public static final int DEFAULT_BOTTOM_MARGIN = 55;

    private HudLayout() {
    }

    public static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            default -> "III";
        };
    }

    /** tick -> "m:ss"（超过 1 小时用 "h:mm:ss"）。 */
    public static String clock(int ticks) {
        int totalSeconds = Math.max(0, ticks) / 20;
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%d:%02d", minutes, seconds);
    }

    public static int anchorX(int screenWidth, int xOffset) {
        return screenWidth / 2 + xOffset;
    }

    public static int anchorY(int screenHeight, int yOffset) {
        return screenHeight - DEFAULT_BOTTOM_MARGIN + yOffset;
    }
}
