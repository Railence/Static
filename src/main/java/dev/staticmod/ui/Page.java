package dev.staticmod.ui;

import static dev.staticmod.ui.Row.*;

import java.util.List;

/** Every tab of the menu and what is on it. */
public record Page(String name, String about, String[] icon, List<Row> rows) {
    static final List<Page> ALL = List.of(
        new Page("Favorites", "Your pinned settings", new String[] {
            "....#....", "....#....", "...###...", "#########", ".#######.",
            "..#####..", "..##.##..", ".##...##.", "........."}, List.of()),
        new Page("Video", "How the game looks", new String[] {
            "#########", "#.......#", "#.......#", "#.......#", "#.......#",
            "#########", "....#....", "..#####..", "........."}, List.of(
            section("View"),
            slider("fov", "Field of view", "How wide you see", 30, 110, 1, ""),
            slider("bright", "Brightness", "Light in dark places", 0, 100, 1, "%"),
            toggle("bob", "View bobbing", "Camera sway when walking"),
            toggle("vignette", "Dark corners", "Shade around the screen edge"),
            section("World"),
            slider("render", "Render distance", "How far you can see", 2, 32, 1, " chunks"),
            choice("clouds", "Clouds", "Clouds in the sky", "Off", "Fast", "Fancy"),
            toggle("shadows", "Entity shadows", "Shadows under mobs"))),
        new Page("Controls", "Looking and moving", new String[] {
            "...##....", "...##....", "...##....", "...#####.", "##.######",
            "#########", ".########", "..######.", "..######."}, List.of(
            section("Camera"),
            slider("sensitivity", "Sensitivity", "Minecraft's own setting", 0, 200, 1, "%"),
            toggle("invert_y", "Invert up and down", "Flip the camera"),
            toggle("invert_x", "Invert left and right", "Flip the camera"),
            section("Movement"),
            toggle("autojump", "Auto jump", "Jump up blocks by itself"),
            toggle("toggle_sprint", "Toggle sprint", "Tap once to keep running"),
            toggle("toggle_sneak", "Toggle sneak", "Tap once to keep sneaking"),
            section("Touch"),
            slider("hold", "Hold time", "Before holding breaks", 150, 800, 50, " ms"),
            info("tap", "Tap and hold", "Set in your launcher"))),
        new Page("HUD", "Info on your screen", new String[] {
            "###...###", "#.......#", "#.......#", ".........", ".........",
            ".........", "#.......#", "#.......#", "###...###"}, List.of(
            section("Layout"),
            button("edit_hud", "Edit layout", "Drag items around", "Open"),
            toggle("hud.background", "Boxes behind text", "Easier to read"),
            section("Show"),
            toggle("hud.fps.on", "FPS", "Frames per second"),
            toggle("hud.coords.on", "Coordinates", "Where you are"),
            toggle("hud.direction.on", "Direction", "Which way you face"),
            toggle("hud.clock.on", "Clock", "Real time"),
            toggle("hud.ping.on", "Ping", "Delay to the server"),
            toggle("hud.armor.on", "Armor durability", "How worn your armor is"),
            toggle("hud.held.on", "Tool durability", "Uses left on the held item"))),
        new Page("Boost", "Get more FPS", new String[] {
            "....###..", "...###...", "..###....", ".######..", "...###...",
            "..###....", ".##......", ".#.......", "........."}, List.of(
            section("One tap"),
            button("preset_fps", "Most FPS", "Lowers the heavy settings", "Apply"),
            button("preset_balanced", "Balanced", "Middle ground", "Apply"),
            button("preset_quality", "Best looks", "Needs a strong device", "Apply"),
            section("Fine tuning"),
            slider("maxfps", "Max FPS", "260 means no limit", 10, 260, 10, ""),
            slider("sim", "Simulation distance", "How far things stay active", 5, 32, 1, " chunks"),
            slider("entities", "Entity distance", "How far mobs show", 50, 500, 25, "%"),
            choice("particles", "Particles", "Small effects", "All", "Less", "Minimal"),
            slider("blend", "Biome blend", "Lower is faster", 0, 7, 1, ""),
            toggle("lighting", "Smooth lighting", "Soft shadows on blocks"),
            toggle("vsync", "VSync", "Match the screen rate"))),
        new Page("Sound", "Volume of everything", new String[] {
            "....#....", "...##..#.", "####..#.#", "####..#.#", "####..#.#",
            "...##..#.", "....#....", ".........", "........."}, List.of(
            section("Main"),
            slider("vol.MASTER", "Master", "All sound", 0, 100, 5, "%"),
            slider("vol.MUSIC", "Music", "Background music", 0, 100, 5, "%"),
            toggle("subtitles", "Subtitles", "Words for sounds"),
            section("World"),
            slider("vol.BLOCKS", "Blocks", "Breaking and placing", 0, 100, 5, "%"),
            slider("vol.PLAYERS", "Players", "Other players", 0, 100, 5, "%"),
            slider("vol.HOSTILE", "Hostile mobs", "Monsters", 0, 100, 5, "%"),
            slider("vol.NEUTRAL", "Friendly mobs", "Animals", 0, 100, 5, "%"),
            slider("vol.RECORDS", "Jukebox", "Music discs", 0, 100, 5, "%"),
            slider("vol.WEATHER", "Weather", "Rain and thunder", 0, 100, 5, "%"),
            slider("vol.AMBIENT", "Ambient", "Cave noises", 0, 100, 5, "%"))),
        new Page("Misc", "Small extras", new String[] {
            ".........", ".##...##.", ".##...##.", ".........", ".........",
            ".##...##.", ".##...##.", ".........", "........."}, List.of(
            section("Chat"),
            slider("chat_size", "Chat size", "How big chat is", 0, 100, 5, "%"),
            slider("chat_opacity", "Chat opacity", "See-through chat text", 0, 100, 5, "%"),
            section("Screen"),
            choice("attack", "Attack indicator", "Cooldown picture", "Off", "Crosshair", "Hotbar"),
            toggle("flashes", "Hide lightning flashes", "Easier on the eyes"),
            slider("blur", "Menu blur", "Blur behind game menus", 0, 10, 1, ""))),
        new Page("Extras", "Your launcher and Static", new String[] {
            "..#####..", "..#...#..", "..#...#..", "..#...#..", "..#...#..",
            "..#...#..", "..#####..", "..##.##..", "..#####.."}, List.of(
            section("This device"),
            info("launcher", "Launcher", "What you play with"),
            info("finger", "Finger input", "Needed for the ball in game"),
            info("resolution", "Resolution", "Set in your launcher"),
            info("camera", "Camera speed", "Set in your launcher"),
            section("About"),
            info("version", "Version", "Static for mobile Java"),
            info("key", "Open key", "Change it in Controls"))),
        new Page("Menu", "Colours and size", new String[] {
            "..#......", "########.", "..#......", "......#..", ".########",
            "......#..", "...#.....", "########.", "...#....."}, List.of(
            section("Colours"),
            colors(),
            button("reset_colors", "Default colours", "Light blue and blue", "Reset"),
            section("Size"),
            button("resize", "Menu size and place", "Move and resize the menu", "Resize"))),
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
