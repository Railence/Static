package dev.staticmod.ui;

import static dev.staticmod.ui.Row.*;

import java.util.List;

/** Every tab of the menu and what is on it. */
public record Page(String name, String about, String[] icon, List<Row> rows) {
    static final List<Page> ALL = List.of(
        new Page("Home", "Quick things first", new String[] {
            "....#....", "...###...", "..#####..", ".#######.", "#########",
            ".##...##.", ".##...##.", ".##...##.", "........."}, List.of()),
        new Page("Video", "Looks and speed", new String[] {
            "#########", "#.......#", "#.......#", "#.......#", "#.......#",
            "#########", "....#....", "..#####..", "........."}, List.of(
            section("Quick"),
            choice("preset", "Graphics preset", "One tap for speed or looks", "Most FPS", "Balanced", "Pretty"),
            slider("render", "Render distance", "How far you can see", 2, 32, 1, " chunks"),
            slider("bright", "Brightness", "Light in dark places", 0, 100, 1, "%"),
            slider("fov", "Field of view", "How wide you see", 30, 110, 1, ""),
            section("Performance"),
            slider("sim", "Simulation distance", "How far things stay active", 5, 32, 1, " chunks"),
            slider("maxfps", "Max FPS", "260 means no limit", 10, 260, 10, ""),
            choice("particles", "Particles", "Small effects", "All", "Less", "Minimal"))),
        new Page("Controls", "Looking and moving", new String[] {
            "...##....", "...##....", "...##....", "...#####.", "##.######",
            "#########", ".########", "..######.", "..######."}, List.of(
            section("Camera"),
            slider("sensitivity", "Sensitivity", "Minecraft's own setting", 0, 200, 1, "%"),
            section("Movement"),
            toggle("toggle_sprint", "Toggle sprint", "Tap once to keep running"),
            toggle("toggle_sneak", "Toggle sneak", "Tap once to keep sneaking"),
            toggle("autojump", "Auto jump", "Jump up blocks by itself"),
            section("Touch"),
            slider("hold", "Hold time", "Before holding breaks", 150, 800, 50, " ms"),
            section("Camera check"),
            info("sizes", "Screen", "Window / picture width"),
            info("scales", "Resolution", "At start / now"))),
        new Page("HUD", "Info on your screen", new String[] {
            "###...###", "#.......#", "#.......#", ".........", ".........",
            ".........", "#.......#", "#.......#", "###...###"}, List.of(
            section("Layout"),
            button("edit_hud", "Edit layout", "Drag items around", "Open"),
            choice("hud.style", "Style", "How the boxes look", "Glass", "Solid", "Clear"),
            section("Show"),
            toggle("hud.fps.on", "FPS", "Frames per second"),
            toggle("hud.coords.on", "Coordinates", "Where you are"),
            toggle("hud.direction.on", "Direction", "Which way you face"),
            toggle("hud.clock.on", "Clock", "Real time"),
            toggle("hud.ping.on", "Ping", "Delay to the server"),
            toggle("hud.armor.on", "Armor durability", "How worn your armor is"),
            toggle("hud.held.on", "Tool durability", "Uses left on the held item"))),
        new Page("Sound", "Quick volume", new String[] {
            "....#....", "...##..#.", "####..#.#", "####..#.#", "####..#.#",
            "...##..#.", "....#....", ".........", "........."}, List.of(
            section("Volume"),
            slider("vol.MASTER", "Master", "All sound", 0, 100, 5, "%"),
            slider("vol.MUSIC", "Music", "Background music", 0, 100, 5, "%"),
            slider("vol.WEATHER", "Weather", "Rain and thunder", 0, 100, 5, "%"))),
        new Page("Menu", "Colours and size", new String[] {
            "..#......", "########.", "..#......", "......#..", ".########",
            "......#..", "...#.....", "########.", "...#....."}, List.of(
            section("Colours"),
            colors(),
            button("reset_colors", "Default colours", "Light blue and blue", "Reset"),
            section("Size"),
            button("resize", "Menu size and place", "Move and resize the menu", "Resize"),
            section("About"),
            info("version", "Version", "Static for mobile Java"))),
        new Page("Ball", "The floating button", new String[] {
            "..#####..", ".#.....#.", "#..###..#", "#.#####.#", "#.#####.#",
            "#.#####.#", "#..###..#", ".#.....#.", "..#####.."}, List.of(
            section("Look"),
            choice("ball.size", "Size", "How big the ball is", "Small", "Normal", "Large", "Huge"),
            slider("ball.opacity", "Opacity in game", "See-through while playing", 20, 100, 5, "%"),
            slider("ball.menuOpacity", "Opacity in menus", "See-through in menus", 20, 100, 5, "%"),
            section("Behaviour"),
            toggle("ball.lock", "Lock in place", "Stop accidental dragging"),
            toggle("ball.snap", "Snap to edge", "Stick to the screen side"),
            toggle("ball.hide", "Hide in game", "Open with Right Shift then"),
            button("ball_reset", "Reset position", "Put the ball back", "Reset"))));
}
