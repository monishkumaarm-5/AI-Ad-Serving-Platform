package com.adplatform.datastructures;

import java.util.HashMap;
import java.util.Map;

/**
 * Simple prefix Trie used for fast interest/keyword matching between a
 * campaign's target interests and a user's watch-history/content-category
 * tags. Supports prefix search so partial keyword overlaps (e.g. "sport" vs
 * "sports", "sporting") still count as matches.
 */
public class Trie {

    private static class Node {
        Map<Character, Node> children = new HashMap<>();
        boolean isEndOfWord = false;
    }

    private final Node root = new Node();

    public void insert(String word) {
        if (word == null || word.isBlank()) return;
        Node current = root;
        for (char c : word.toLowerCase().trim().toCharArray()) {
            current = current.children.computeIfAbsent(c, k -> new Node());
        }
        current.isEndOfWord = true;
    }

    public boolean search(String word) {
        Node node = findNode(word);
        return node != null && node.isEndOfWord;
    }

    /** true if any inserted word starts with, or is a prefix of, `word` */
    public boolean startsWith(String prefix) {
        return findNode(prefix) != null;
    }

    /** true if `word` matches any inserted keyword either exactly or as a prefix match either direction */
    public boolean matches(String word) {
        if (word == null || word.isBlank()) return false;
        return search(word) || startsWith(word);
    }

    private Node findNode(String word) {
        if (word == null) return null;
        Node current = root;
        for (char c : word.toLowerCase().trim().toCharArray()) {
            current = current.children.get(c);
            if (current == null) return null;
        }
        return current;
    }

    public static Trie fromCsv(String csv) {
        Trie trie = new Trie();
        if (csv != null && !csv.isBlank()) {
            for (String token : csv.split(",")) {
                trie.insert(token);
            }
        }
        return trie;
    }
}
