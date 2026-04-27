package com.exam.utils;

import cn.hutool.crypto.digest.DigestUtil;

import java.util.*;

public class HashUtils {

    public static String md5(String content) {
        if (content == null || content.trim().isEmpty()) {
            return "";
        }
        return DigestUtil.md5Hex(content.trim().toLowerCase());
    }

    public static String simHash(String content) {
        if (content == null || content.trim().isEmpty()) {
            return "";
        }
        
        String cleanContent = content.trim().toLowerCase();
        List<String> words = extractWords(cleanContent);
        
        int[] bits = new int[64];
        for (String word : words) {
            long hash = wordHash(word);
            for (int i = 0; i < 64; i++) {
                if ((hash & (1L << i)) != 0) {
                    bits[i]++;
                } else {
                    bits[i]--;
                }
            }
        }
        
        StringBuilder sb = new StringBuilder();
        for (int bit : bits) {
            sb.append(bit > 0 ? '1' : '0');
        }
        
        return bitsToHex(sb.toString());
    }

    private static List<String> extractWords(String content) {
        List<String> words = new ArrayList<>();
        
        String[] parts = content.split("[\\s\\p{Punct}]+");
        for (String part : parts) {
            if (part.length() > 0) {
                if (part.length() <= 2) {
                    words.add(part);
                } else {
                    for (int i = 0; i <= part.length() - 2; i++) {
                        words.add(part.substring(i, i + 2));
                    }
                }
            }
        }
        
        return words;
    }

    private static long wordHash(String word) {
        long hash = 5381;
        for (char c : word.toCharArray()) {
            hash = ((hash << 5) + hash) + c;
        }
        return hash;
    }

    private static String bitsToHex(String bits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bits.length(); i += 4) {
            String nibble = bits.substring(i, i + 4);
            int value = Integer.parseInt(nibble, 2);
            sb.append(Integer.toHexString(value));
        }
        return sb.toString();
    }

    public static int hammingDistance(String hash1, String hash2) {
        if (hash1 == null || hash2 == null) {
            return Integer.MAX_VALUE;
        }
        if (hash1.length() != hash2.length()) {
            return Integer.MAX_VALUE;
        }
        
        int distance = 0;
        for (int i = 0; i < hash1.length(); i++) {
            if (hash1.charAt(i) != hash2.charAt(i)) {
                distance++;
            }
        }
        return distance;
    }

    public static double hammingSimilarity(String hash1, String hash2) {
        int distance = hammingDistance(hash1, hash2);
        if (distance == Integer.MAX_VALUE) {
            return 0.0;
        }
        int maxLength = Math.max(hash1.length(), hash2.length());
        return 1.0 - (double) distance / maxLength;
    }

    public static String generateContentHash(String content) {
        if (content == null || content.trim().isEmpty()) {
            return "";
        }
        String normalized = content.trim().replaceAll("\\s+", " ").toLowerCase();
        return md5(normalized);
    }
}
