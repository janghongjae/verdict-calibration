package io.github.hjjang.calibration.report;

/**
 * 한글이 섞인 표를 터미널에서 가지런히 보이게 한다.
 *
 * <p>한글과 한자는 고정폭 글꼴에서 두 칸을 차지한다.
 * {@code String.format}의 자리 수는 글자 수를 세므로, 한글이 섞이면 열이 어긋난다.
 *
 * @author hjjang
 */
final class TextTable {

    private TextTable() {
    }

    /** 왼쪽 정렬로 채운다. */
    static String left(String text, int width) {
        return text + " ".repeat(Math.max(0, width - displayWidth(text)));
    }

    /** 오른쪽 정렬로 채운다. */
    static String right(String text, int width) {
        return " ".repeat(Math.max(0, width - displayWidth(text))) + text;
    }

    /** 고정폭 글꼴에서 차지하는 칸 수. */
    static int displayWidth(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            width += isWide(text.charAt(i)) ? 2 : 1;
        }
        return width;
    }

    private static boolean isWide(char c) {
        return (c >= 0x1100 && c <= 0x115F)
                || (c >= 0x2E80 && c <= 0xA4CF)
                || (c >= 0xAC00 && c <= 0xD7A3)
                || (c >= 0xF900 && c <= 0xFAFF)
                || (c >= 0xFE30 && c <= 0xFE6F)
                || (c >= 0xFF00 && c <= 0xFF60)
                || (c >= 0xFFE0 && c <= 0xFFE6);
    }
}
