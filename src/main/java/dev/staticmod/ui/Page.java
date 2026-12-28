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
            choice("preset", "Graphics Preset", "Performance or visual quality", "Fast", "Medium", "Fancy"),
            slider("render", "Render Distance", "Visible chunks", 2, 32, 1, " chunks"),
            slider("bright", "Brightness", "Visibility in dark areas", 0, 100, 1, "%"),
            slider("fov", "FOV", "Field of view", 30, 110, 5, ""),
            section("Performance"),
            slider("sim", "Simulation Distance", "Chunks that stay active", 5, 32, 1, " chunks"),
            slider("maxfps", "Max Framerate", "260 is unlimited", 10, 260, 10, ""),
            choice("particles", "Particles", "Amount of particle effects", "All", "Decreased", "Minimal"))),
        new Page("Controls", "Camera and movement", new String[] {
            "...##....", "...##....", "...##....", "...#####.", "##.######",
            "#########", ".########", "..######.", "..######."}, List.of(
            section("Camera"),
            slider("sensitivity", "Sensitivity", "Look speed", 0, 200, 1, "%"),
            section("Movement"),
            toggle("toggle_sprint", "Toggle Sprint", "Press once to keep sprinting"),
            toggle("toggle_sneak", "Toggle Sneak", "Press once to keep sneaking"),
            toggle("autojump", "Auto-Jump", "Jump up blocks automatically"))),
        new Page("HUD", "On-screen information", new String[] {
            "###...###", "#.......#", "#.......#", ".........", ".........",
            ".........", "#.......#", "#.......#", "###...###"}, List.of(
            section("Layout"),
            button("edit_hud", "Edit Layout", "Move, resize and recolor", "Open"),
            choice("hud.look", "Style", "Look of HUD elements", "Glass", "Solid", "Clear", "Tile", "Neon", "Round"),
            section("Show"),
            toggle("hud.fps.on", "FPS", "Frames per second"),
            toggle("hud.coords.on", "Coordinates", "Your position"),
            toggle("hud.direction.on", "Direction", "The way you are facing"),
            toggle("hud.clock.on", "Clock", "Time of day on your device"),
            toggle("hud.ping.on", "Ping", "Server latency"),
            toggle("hud.armor.on", "Armor Durability", "Remaining armor durability"),
            toggle("hud.held.on", "Tool Durability", "Uses left on the held item"))),
        new Page("Sound", "Volume controls", new String[] {
            "....#....", "...##..#.", "####..#.#", "####..#.#", "####..#.#",
            "...##..#.", "....#....", ".........", "........."}, List.of(
            section("Volume"),
            slider("vol.MASTER", "Master Volume", "All sounds", 0, 100, 5, "%"),
            slider("vol.MUSIC", "Music", "Background music", 0, 100, 5, "%"),
            slider("vol.WEATHER", "Weather", "Rain and thunder", 0, 100, 5, "%"),
            section("Menu Sounds"),
            toggle("ui.sounds", "Static Sounds", "Clicks and chimes from this menu"),
            slider("ui.volume", "Static Sound Volume", "How loud they are", 0, 100, 5, "%"))),
        new Page("Menu", "Colors, size and motion", new String[] {
            "..#......", "########.", "..#......", "......#..", ".########",
            "......#..", "...#.....", "########.", "...#....."}, List.of(
            section("Colors"),
            colors(),
            button("reset_colors", "Reset Colors", "Restore default colors", "Reset"),
            section("Size"),
            slider("menu.scale", "Menu Size", "Scale of this menu", 25, 100, 5, "%"),
            section("Motion"),
            toggle("ui.motion", "Animations", "Turn off for a still menu"),
            section("About"),
            info("version", "Version", "Static for Mobile Java"))),
        new Page("Ball", "Floating button settings", new String[] {
            "..#####..", ".#.....#.", "#..###..#", "#.#####.#", "#.#####.#",
            "#.#####.#", "#..###..#", ".#.....#.", "..#####.."}, List.of(
            section("Hold Action"),
            choice("ball.hold", "Action", "What holding the ball does", "Off", "Screenshot", "Keybind", "Pop-up"),
            slider("ball.holdTime", "Hold Time", "How long to hold the ball", 5, 50, 5, " s"),
            button("ball.key", "Keybind", "", "Change"),
            section("Look"),
            choice("ball.size", "Size", "Size of the ball", "Small", "Medium", "Big", "Huge"),
            slider("ball.opacity", "Opacity In-Game", "Visibility while playing", 20, 100, 5, "%"),
            slider("ball.menuOpacity", "Opacity In Menus", "Visibility in menus", 20, 100, 5, "%"),
            section("Behaviour"),
            toggle("ball.lock", "Lock Position", "Prevent accidental dragging"),
            toggle("ball.snap", "Snap to Edge", "Keep the ball at the screen side"),
            toggle("ball.hide", "Hide In-Game", "Right Shift still opens the menu"),
            button("ball_reset", "Reset Position", "Return the ball to its default spot", "Reset"))),
        new Page("Shortcuts", "Your own buttons", new String[] {
            "....###..", "...###...", "..###....", ".######..", "...####..",
            "....##...", "...##....", "..##.....", "..#......"}, List.of(
            section("Use"),
            button("short_list", "Shortcut List", "Every shortcut in one place", "Open"),
            button("short_move", "Screen Buttons", "Place and style them", "Move"),
            section("Your Shortcuts"),
            button("slot.1", "Shortcut 1", "", "Edit"),
            button("slot.2", "Shortcut 2", "", "Edit"),
            button("slot.3", "Shortcut 3", "", "Edit"),
            button("slot.4", "Shortcut 4", "", "Edit"),
            button("slot.5", "Shortcut 5", "", "Edit"),
            button("slot.6", "Shortcut 6", "", "Edit"),
            button("slot.7", "Shortcut 7", "", "Edit"),
            button("slot.8", "Shortcut 8", "", "Edit"))));
}
