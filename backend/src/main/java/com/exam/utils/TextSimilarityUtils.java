package com.exam.utils;

import java.util.HashSet;
import java.util.Set;

public class TextSimilarityUtils {

    public static double calculateLevenshteinSimilarity(String str1, String str2) {
        if (str1 == null || str2 == null) {
            return 0.0;
        }
        if (str1.equals(str2)) {
            return 1.0;
        }
        
        int len1 = str1.length();
        int len2 = str2.length();
        if (len1 == 0 || len2 == 0) {
            return 0.0;
        }
        
        int[][] dp = new int[len1 + 1][len2 + 1];
        
        for (int i = 0; i <= len1; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= len2; j++) {
            dp[0][j] = j;
        }
        
        for (int i = 1; i <= len1; i++) {
            char c1 = str1.charAt(i - 1);
            for (int j = 1; j <= len2; j++) {
                char c2 = str2.charAt(j - 1);
                int cost = (c1 == c2) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
            }
        }
        
        int maxLen = Math.max(len1, len2);
        return 1.0 - (double) dp[len1][len2] / maxLen;
    }

    public static double calculateJaccardSimilarity(String str1, String str2) {
        if (str1 == null || str2 == null) {
            return 0.0;
        }
        if (str1.equals(str2)) {
            return 1.0;
        }
        
        Set<Character> set1 = new HashSet<>();
        Set<Character> set2 = new HashSet<>();
        
        for (char c : str1.toCharArray()) {
            set1.add(c);
        }
        for (char c : str2.toCharArray()) {
            set2.add(c);
        }
        
        Set<Character> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);
        
        Set<Character> union = new HashSet<>(set1);
        union.addAll(set2);
        
        if (union.size() == 0) {
            return 0.0;
        }
        
        return (double) intersection.size() / union.size();
    }

    public static double calculateCombinedSimilarity(String str1, String str2) {
        double levenshtein = calculateLevenshteinSimilarity(str1, str2);
        double jaccard = calculateJaccardSimilarity(str1, str2);
        return levenshtein * 0.6 + jaccard * 0.4;
    }

    public static double calculateCosineSimilarity(String str1, String str2) {
        if (str1 == null || str2 == null) {
            return 0.0;
        }
        
        int[] vector1 = buildCharacterVector(str1);
        int[] vector2 = buildCharacterVector(str2);
        
        long dotProduct = 0;
        long norm1 = 0;
        long norm2 = 0;
        
        for (int i = 0; i < vector1.length; i++) {
            dotProduct += (long) vector1[i] * vector2[i];
            norm1 += (long) vector1[i] * vector1[i];
            norm2 += (long) vector2[i] * vector2[i];
        }
        
        if (norm1 == 0 || norm2 == 0) {
            return 0.0;
        }
        
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    private static int[] buildCharacterVector(String str) {
        int[] vector = new int[65536];
        for (char c : str.toCharArray()) {
            if (c < 65536) {
                vector[c]++;
            }
        }
        return vector;
    }

    public static boolean isDuplicate(String content1, String content2, double threshold) {
        double similarity = calculateCombinedSimilarity(content1, content2);
        return similarity >= threshold;
    }

    public static boolean isDuplicate(String content1, String content2) {
        return isDuplicate(content1, content2, 0.85);
    }
}
