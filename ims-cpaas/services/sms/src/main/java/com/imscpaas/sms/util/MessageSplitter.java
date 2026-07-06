package com.imscpaas.sms.util;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class MessageSplitter {

    private static final int GSM7_MAX_SEGMENT_LENGTH = 160;
    private static final int GSM7_MULTIPART_SEGMENT_LENGTH = 153;
    private static final int UCS2_MAX_SEGMENT_LENGTH = 70;
    private static final int UCS2_MULTIPART_SEGMENT_LENGTH = 67;

    private static final Pattern GSM7_BASIC_CHARSET = Pattern.compile(
            "^[A-Za-z0-9 \\r\\n@£$¥èéùìòÇØøÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ!\"#$%&'()*+,\\-./:;<=>?¡ÄÖÑÜ§¿äöñüà{}^\\\\\\[~\\]|€]*$");

    public SplitResult split(String message) {
        if (message == null || message.isEmpty()) {
            return SplitResult.builder()
                    .segments(List.of(""))
                    .segmentCount(1)
                    .encoding("GSM7")
                    .build();
        }

        boolean isUcs2 = !isGsm0338(message);
        String encoding = isUcs2 ? "UCS2" : "GSM7";

        int maxLen;
        int multipartLen;
        if (isUcs2) {
            maxLen = UCS2_MAX_SEGMENT_LENGTH;
            multipartLen = UCS2_MULTIPART_SEGMENT_LENGTH;
        } else {
            maxLen = GSM7_MAX_SEGMENT_LENGTH;
            multipartLen = GSM7_MULTIPART_SEGMENT_LENGTH;
        }

        List<String> segments;
        int segmentCount;

        if (message.length() <= maxLen) {
            segments = List.of(message);
            segmentCount = 1;
        } else {
            segments = splitIntoParts(message, multipartLen);
            segmentCount = segments.size();
        }

        return SplitResult.builder()
                .segments(segments)
                .segmentCount(segmentCount)
                .encoding(encoding)
                .build();
    }

    public int calculateSegments(String message) {
        return split(message).getSegmentCount();
    }

    private boolean isGsm0338(String message) {
        return GSM7_BASIC_CHARSET.matcher(message).matches();
    }

    private List<String> splitIntoParts(String message, int partLength) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        while (start < message.length()) {
            int end = Math.min(start + partLength, message.length());
            if (end < message.length()) {
                end = findBreakPoint(message, start, end);
            }
            parts.add(message.substring(start, end));
            start = end;
        }
        return parts;
    }

    private int findBreakPoint(String message, int start, int preferredEnd) {
        int end = preferredEnd;
        if (end >= message.length()) {
            return message.length();
        }
        while (end > start && !Character.isWhitespace(message.charAt(end - 1))) {
            end--;
        }
        if (end == start) {
            return preferredEnd;
        }
        return end;
    }

    @Data
    @lombok.Builder
    public static class SplitResult {
        private final List<String> segments;
        private final int segmentCount;
        private final String encoding;
    }
}
