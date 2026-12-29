package me.zombie_striker.qg.utils;

import org.bukkit.ChatColor;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class LocalUtils {
    private static final Pattern HEX_COLOR = Pattern.compile("&(#[A-Fa-f0-9]{6})");
    private static boolean hexColorSupport;

    static {
        try {
            Class<?> CLASS_CHAT_COLOR_BUNGEE = Class.forName("net.md_5.bungee.api.ChatColor");
            CLASS_CHAT_COLOR_BUNGEE.getDeclaredMethod("of", String.class);
            hexColorSupport = true;
        } catch (ClassNotFoundException | NoSuchMethodException | LinkageError e) {
            hexColorSupport = false;
        }
    }

    private static String translateAlternateHexColorCodes(Character c,String string){
        string = ChatColor.translateAlternateColorCodes(c, string);
        if (!string.contains("&#")) return string;
        Matcher matcher = HEX_COLOR.matcher(string);
        StringBuffer result = new StringBuffer();
        while (matcher.find())
            matcher.appendReplacement(result, net.md_5.bungee.api.ChatColor.of(matcher.group(1)).toString());
        return matcher.appendTail(result).toString();
    }

    public static String colorize(String string){
        return hexColorSupport ? translateAlternateHexColorCodes('&',string) : ChatColor.translateAlternateColorCodes('&', string);
    }

    public static List<String> colorize(List<String> strings){
        return strings.stream().map(LocalUtils::colorize).collect(Collectors.toList());
    }

    public static String[] colorize(String... strings){
        return Stream.of(strings).map(LocalUtils::colorize).toArray(String[]::new);
    }

    public static boolean isHexColorSupported() {
        return hexColorSupport;
    }
}