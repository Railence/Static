package dev.staticmod.ui;

import static dev.staticmod.ui.Row.*;

import java.util.List;

/** Every tab of the menu and what is on it. */
public record Page(String name, String about, String[] icon, List<Row> rows) {
    static final List<Page> ALL = List.of(
        new Page("Favorites", "Your most used settings", new String[] {
            "....#....", "....#....", "...###...", "#########", ".#######.",
            "..#####..", "..##.##..", ".##...##.", "........."}, List.of()),
        new Page("Video", "How the game looks and runs", new String[] {
            "#########", "#.......#", "#.......#", "#.......#", "#.......#",
            "#########", "....#....", "..#####..", "........."}, List.of(
            section("Distance"),
            slider("render", "Render distance", "How far you can see", 2, 32, " chunks"),
            slider("sim", "Simulation distance", "How far things stay active", 5, 32, " chunks"),
            slider("bright", "Brightness", "Light in dark places", 0, 100, "%"),
            section("Performance"),
            soonChoice("Graphics preset", "Change many settings at once", "Battery", "Balanced", "Quality"),
            soonSlider("Max FPS", "Frame limit"),
            soonChoice("Particles", "Small effects", "All", "Less", "Minimal"),
            soonSlider("Entity distance", "How far mobs show"),
            soonSwitch("Clouds", "Draw clouds in the sky"),
            soonSwitch("Entity shadows", "Shadows under mobs"),
            section("View"),
            soonSlider("Field of view", "How wide you see"),
            soonSwitch("View bobbing", "Camera sway when walking"),
            soonSwitch("Fullbright", "Some servers forbid this"))),
        new Page("Touch", "Your fingers in game", new String[] {
            "...##....", "...##....", "...##....", "...#####.", "##.######",
            "#########", ".########", "..######.", "..######."}, List.of(
            section("Gestures"),
            info("tap", "Tap to place or use", "Set in DroidBridge"),
            info("tap", "Hold to break", "Set in DroidBridge"),
            soonSlider("Hold time", "How long before breaking"),
            soonSwitch("Double tap to offhand", "Tap a hotbar slot twice"),
            section("Camera"),
            info("camera", "Camera speed", "Set in DroidBridge"))),
        new Page("Ball", "The floating button", new String[] {
            "..#####..", ".#.....#.", "#..###..#", "#.#####.#", "#.#####.#",
            "#.#####.#", "#..###..#", ".#.....#.", "..#####.."}, List.of(
            section("Look"),
            soonSlider("Size", "Small to large"),
            soonSlider("Opacity in game", "See-through while playing"),
            soonSlider("Opacity in menus", "See-through in menus"),
            section("Behaviour"),
            soonSwitch("Lock in place", "Stop accidental dragging"),
            soonSwitch("Snap to edge", "Stick to the screen side"),
            soonSwitch("Hide ball", "Open with a key instead"),
            soonButton("Reset position", "Put the ball back", "Reset"))),
        new Page("HUD", "Info on your screen", new String[] {
            "###...###", "#.......#", "#.......#", ".........", ".........",
            ".........", "#.......#", "#.......#", "###...###"}, List.of(
            section("Layout"),
            button("edit_hud", "Edit layout", "Drag items around", "Open"),
            section("Information"),
            soonSwitch("FPS", "Frames per second"),
            soonSwitch("Coordinates", "Where you are"),
            soonSwitch("Direction", "Which way you face"),
            soonSwitch("Ping", "Delay to the server"),
            soonSwitch("Clock", "Real time"),
            section("Gear"),
            soonSwitch("Armor durability", "How worn your armor is"),
            soonSwitch("Held item durability", "How worn your tool is"),
            soonSwitch("Arrows and totems", "How many you carry"),
            soonSwitch("Potion timers", "Time left on effects"))),
        new Page("Comfort", "Small helpers", new String[] {
            ".##...##.", "####.####", "#########", "#########", "#########",
            ".#######.", "..#####..", "...###...", "....#...."}, List.of(
            section("Movement"),
            soonSwitch("Toggle sprint", "Tap once to keep running"),
            soonSwitch("Toggle sneak", "Tap once to keep sneaking"),
            section("View"),
            soonSwitch("Zoom button", "Look far away"),
            soonSlider("Zoom level", "How close zoom gets"),
            soonButton("Crosshair", "Colour, size and shape", "Edit"),
            section("Helpers"),
            soonSwitch("Low durability warning", "Before your tool breaks"),
            soonSwitch("Death location", "Find your items again"),
            soonButton("Waypoints", "Save places", "Open"))),
        new Page("Launcher", "Settings from your launcher", new String[] {
            "..#####..", "..#...#..", "..#...#..", "..#...#..", "..#...#..",
            "..#...#..", "..#####..", "..##.##..", "..#####.."}, List.of(
            section("This device"),
            info("launcher", "Launcher", "What you play with"),
            info("finger", "Finger input", "Needed for the ball in game"),
            info("resolution", "Resolution", "Set in your launcher"),
            info("camera", "Camera speed", "Set in your launcher"),
            section("Controls"),
            soonSlider("Resolution scale", "Still being researched"),
            soonSlider("Camera sensitivity", "Still being researched"))),
        new Page("Menu", "This menu and about Static", new String[] {
            "..#......", "########.", "..#......", "......#..", ".########",
            "......#..", "...#.....", "########.", "...#....."}, List.of(
            section("Appearance"),
            soonChoice("Menu size", "Bigger or smaller menu", "Small", "Normal", "Large"),
            soonChoice("Accent colour", "Colour of buttons", "Blue", "Aqua", "Purple"),
            soonSwitch("Help texts", "Short line under each name"),
            section("Data"),
            soonButton("Reset everything", "Back to the start", "Reset"),
            section("About"),
            info("version", "Version", "Static for mobile Java"),
            info("key", "Open key", "Change it in Controls"))));
}
