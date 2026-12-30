package com.bustpvp.client.module;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Persistent, per-module settings used by the BUSTPVP ClickGUI.
 * Settings are deliberately declared per module; modules do not share mutable values.
 */
public final class ModuleSettings {
    public enum Kind { TOGGLE, SLIDER, MODE }

    public static final class Setting {
        private final String key;
        private final String label;
        private final Kind kind;
        private final double min;
        private final double max;
        private final double step;
        private final List<String> modes;
        private double numberValue;
        private boolean booleanValue;
        private int modeIndex;

        private Setting(String key, String label, boolean value) {
            this.key = key; this.label = label; this.kind = Kind.TOGGLE;
            this.booleanValue = value; this.min = 0; this.max = 1; this.step = 1; this.modes = List.of();
        }
        private Setting(String key, String label, double value, double min, double max, double step) {
            this.key = key; this.label = label; this.kind = Kind.SLIDER;
            this.numberValue = value; this.min = min; this.max = max; this.step = step; this.modes = List.of();
        }
        private Setting(String key, String label, int selected, String... modes) {
            this.key = key; this.label = label; this.kind = Kind.MODE;
            this.modes = List.of(modes); this.modeIndex = Math.max(0, Math.min(selected, this.modes.size() - 1));
            this.min = 0; this.max = Math.max(0, this.modes.size() - 1); this.step = 1;
        }

        public String key() { return key; }
        public String label() { return label; }
        public Kind kind() { return kind; }
        public boolean booleanValue() { return booleanValue; }
        public double numberValue() { return numberValue; }
        public double min() { return min; }
        public double max() { return max; }
        public List<String> modes() { return modes; }
        public String modeValue() { return modes.isEmpty() ? "" : modes.get(modeIndex); }

        public void toggle() {
            if (kind == Kind.TOGGLE) booleanValue = !booleanValue;
        }
        public void cycle() {
            if (kind == Kind.MODE && !modes.isEmpty()) modeIndex = (modeIndex + 1) % modes.size();
        }
        public void setFromRatio(double ratio) {
            if (kind != Kind.SLIDER) return;
            double clamped = Math.max(0.0, Math.min(1.0, ratio));
            double raw = min + (max - min) * clamped;
            numberValue = Math.max(min, Math.min(max, Math.round(raw / step) * step));
        }
        private String serialized() {
            return switch (kind) {
                case TOGGLE -> Boolean.toString(booleanValue);
                case SLIDER -> Double.toString(numberValue);
                case MODE -> Integer.toString(modeIndex);
            };
        }
        private void read(String value) {
            try {
                switch (kind) {
                    case TOGGLE -> booleanValue = Boolean.parseBoolean(value);
                    case SLIDER -> numberValue = Math.max(min, Math.min(max, Double.parseDouble(value)));
                    case MODE -> modeIndex = Math.max(0, Math.min(modes.size() - 1, Integer.parseInt(value)));
                }
            } catch (RuntimeException ignored) { }
        }
    }

    private static final Map<String, List<Setting>> SETTINGS = new LinkedHashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-settings.properties");

    private ModuleSettings() { }

    private static Setting toggle(String key, String label, boolean value) { return new Setting(key, label, value); }
    private static Setting slider(String key, String label, double value, double min, double max, double step) {
        return new Setting(key, label, value, min, max, step);
    }
    private static Setting mode(String key, String label, int selected, String... values) {
        return new Setting(key, label, selected, values);
    }
    private static void add(String module, Setting... settings) {
        SETTINGS.put(module, new ArrayList<>(List.of(settings)));
    }

    public static void registerDefaults() {
        if (!SETTINGS.isEmpty()) return;
        add("Fullbright", slider("gamma", "Яркость", 16, 1, 16, 1));
        add("ESPEntity", slider("range", "Дальность ESP", 64, 8, 256, 8),
            toggle("showPlayers", "Показывать игроков", true),
            toggle("showMobs", "Показывать мобов", true));
        add("StorageESP", slider("range", "Дальность хранилищ", 32, 8, 32, 4),
            toggle("showChests", "Обычные сундуки", true),
            toggle("showEnderChests", "Эндер-сундуки", true),
            toggle("showBarrels", "Бочки", true));
        add("ItemESP", slider("range", "Дальность предметов", 64, 8, 256, 8),
            toggle("showName", "Показывать название предмета", true));
        add("ChestESP", slider("range", "Дальность сундуков", 32, 8, 32, 4));
        add("Tracers", slider("range", "Дальность линий", 128, 8, 256, 8),
            toggle("players", "Линии к игрокам", true),
            toggle("items", "Линии к предметам", false),
            mode("color", "Цвет линий", 0, "Фиолетовый", "Красный", "Зелёный", "Голубой", "Белый"));
        add("NameTags", slider("scale", "Размер имён", 1.0, 0.5, 2.0, 0.1),
            toggle("showHealth", "Показывать здоровье", true),
            toggle("showDistance", "Показывать расстояние", true));
        add("TargetHUD", toggle("showHealth", "Показывать здоровье", true),
            toggle("showDistance", "Показывать расстояние", true),
            toggle("showBar", "Полоса здоровья", true));
        add("Zoom", slider("fov", "Угол приближения", 30, 10, 70, 1),
            mode("smooth", "Плавность", 1, "Обычная", "Плавная"));
        add("Crosshair", slider("length", "Длина линий", 6, 2, 16, 1),
            slider("thickness", "Толщина", 2, 1, 5, 1),
            slider("gap", "Промежуток", 3, 0, 10, 1),
            mode("style", "Стиль", 0, "Крест", "Точка", "Крест с точкой"),
            mode("color", "Цвет", 0, "Белый", "Фиолетовый", "Красный", "Зелёный", "Голубой"),
            toggle("outline", "Тёмная обводка", true));
        add("SkyShader", mode("preset", "Стиль неба", 0, "Реалистичное", "Фантазия", "Закат", "Космос"),
            slider("brightness", "Яркость неба", 1.0, 0.2, 2.0, 0.1),
            slider("saturation", "Насыщенность", 1.0, 0.0, 2.0, 0.1),
            toggle("stars", "Звёзды", true),
            toggle("customClouds", "Кастомные облака", false),
            toggle("sunGlow", "Свечение солнца", true));
        add("AutoAccept", mode("requestMode", "Тип запросов", 0, "Только TPA", "TPA и TPAHere"),
            slider("delayTicks", "Задержка", 40, 0, 200, 5),
            toggle("notify", "Уведомлять о принятии", true));
        add("AutoGG", mode("message", "Сообщение", 0, "GG", "EZ", "WP", "Good game"),
            slider("delayTicks", "Задержка", 0, 0, 100, 5));
        add("AutoFish", slider("recastDelay", "Задержка перезаброса", 10, 1, 40, 1),
            toggle("autoRecast", "Автоматический перезаброс", true),
            toggle("soundAlert", "Звуковое уведомление", false));
        add("AutoRespawn", slider("delayTicks", "Задержка возрождения", 0, 0, 100, 5));
        add("AutoLeave", slider("healthThreshold", "Порог здоровья", 4.0, 1.0, 20.0, 1.0));
        add("Notifications", toggle("chatMessages", "Сообщения в чате", true));
        add("AutoTotem", slider("healthThreshold", "Порог здоровья", 20.0, 1.0, 20.0, 1.0));
        add("AutoTool", toggle("restoreSlot", "Возвращать прежний слот", true));
        add("AutoToolSwap", toggle("restoreSlot", "Возвращать прежний слот", true));
        add("AutoEat", slider("foodLevel", "Порог голода", 17, 1, 20, 1),
            toggle("onlyWhenSafe", "Только в безопасном месте", false),
            toggle("allowOffhand", "Использовать еду из второй руки", true));
        add("AutoSprint", mode("sprintMode", "Режим бега", 0, "Обычный", "Всегда при движении"),
            toggle("stopWhileUsing", "Останавливать при использовании предмета", true));
        add("ToggleSprint", mode("sprintMode", "Режим бега", 0, "Обычный", "Удерживать"));
        add("AutoWalk", mode("walkMode", "Режим ходьбы", 0, "Вперёд", "По направлению взгляда"));
        add("AutoJump", slider("jumpDelay", "Интервал прыжка", 1, 1, 20, 1));
        add("AntiAFK", slider("intervalSeconds", "Интервал действия", 240, 30, 600, 10),
            mode("action", "Действие", 0, "Прыжок", "Поворот", "Прыжок и поворот"));
        add("CommandSlots", toggle("showHints", "Показывать подсказки", true));
        add("Keystrokes", slider("scale", "Масштаб", 1.0, 0.5, 2.0, 0.1),
            toggle("showMouse", "Показывать кнопки мыши", true));
        add("PlayerArrows", slider("range", "Дальность стрелок", 128, 16, 256, 16),
            slider("maxPlayers", "Максимум игроков", 16, 1, 32, 1),
            toggle("showDistance", "Показывать расстояние", true));
        add("PlayerRadar", slider("range", "Радиус радара", 128, 16, 256, 16),
            slider("maxPlayers", "Максимум игроков", 16, 1, 32, 1),
            toggle("showDistance", "Показывать расстояние", true));
        add("CoordinatesHUD", toggle("showX", "Показывать X", true),
            toggle("showY", "Показывать Y", true),
            toggle("showZ", "Показывать Z", true),
            toggle("showDirection", "Показывать направление", true),
            mode("format", "Формат координат", 0, "XYZ", "Округлённые блоки"));
        add("ArmorHUD", toggle("showName", "Название предмета", true),
            toggle("showDurability", "Прочность в процентах", true),
            toggle("showEmptySlots", "Показывать пустые слоты", false));
        add("PotionHUD", toggle("showDuration", "Время эффекта", true),
            toggle("showAmplifier", "Уровень эффекта", true));
        add("FPSHUD", toggle("showLabel", "Показывать подпись FPS", true),
            mode("color", "Цвет FPS", 0, "Белый", "Фиолетовый", "Зелёный", "Голубой", "Красный"));
        add("PingHUD", toggle("showLabel", "Показывать подпись Ping", true),
            mode("color", "Цвет Ping", 0, "Белый", "Фиолетовый", "Зелёный", "Голубой", "Красный"));
        add("TotemHUD", toggle("showLabel", "Показывать подпись Totems", true),
            mode("color", "Цвет счётчика", 0, "Золотой", "Фиолетовый", "Белый", "Зелёный"));
        add("CompassHUD", mode("style", "Стиль компаса", 0, "Русский", "Английский", "Краткий"),
            toggle("showDegrees", "Показывать угол поворота", true),
            toggle("showLabel", "Показывать подпись", true));
        add("Speedometer", mode("unit", "Единицы скорости", 0, "Блок/с", "Км/ч"),
            mode("precision", "Точность", 1, "Целые", "Два знака"),
            toggle("showLabel", "Показывать подпись", true),
            toggle("showVerticalSpeed", "Показывать скорость по вертикали", false));
        add("SafeWalk", toggle("onlyOnGround", "Только на земле", true));
        add("Spider", slider("climbSpeed", "Скорость подъёма", 0.20, 0.05, 0.42, 0.01));
        add("Step", slider("height", "Высота шага", 1.0, 1.0, 2.5, 0.5),
            slider("cooldownTicks", "Задержка", 4, 1, 10, 1));
        add("NoSlow", toggle("whileUsing", "При использовании предмета", true),
            toggle("whileBlocking", "При блокировании щитом", true));
        add("ClockHUD", mode("clockType", "Тип времени", 0, "Игровое", "Реальное"),
            mode("timeFormat", "Формат времени", 0, "24 часа", "12 часов"),
            toggle("showSeconds", "Показывать секунды", true),
            toggle("showLabel", "Показывать подпись", true));
    }

    public static boolean bool(String moduleName, String key, boolean fallback) {
        return SETTINGS.getOrDefault(moduleName, List.of()).stream()
            .filter(setting -> setting.key().equals(key) && setting.kind() == Kind.TOGGLE)
            .map(Setting::booleanValue).findFirst().orElse(fallback);
    }

    public static String mode(String moduleName, String key, String fallback) {
        return SETTINGS.getOrDefault(moduleName, List.of()).stream()
            .filter(setting -> setting.key().equals(key) && setting.kind() == Kind.MODE)
            .map(Setting::modeValue).findFirst().orElse(fallback);
    }

    public static double number(String moduleName, String key, double fallback) {
        return SETTINGS.getOrDefault(moduleName, List.of()).stream()
            .filter(setting -> setting.key().equals(key) && setting.kind() == Kind.SLIDER)
            .mapToDouble(Setting::numberValue).findFirst().orElse(fallback);
    }

    public static List<Setting> forModule(String moduleName) {
        return SETTINGS.getOrDefault(moduleName, List.of());
    }

    public static void toggle(Setting setting) { setting.toggle(); save(); }
    public static void cycle(Setting setting) { setting.cycle(); save(); }
    public static void setFromRatio(Setting setting, double ratio) { setting.setFromRatio(ratio); save(); }

    public static void load() {
        registerDefaults();
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
            SETTINGS.forEach((module, settings) -> settings.forEach(setting ->
                setting.read(properties.getProperty(module + "." + setting.key(), setting.serialized()))));
        } catch (IOException ignored) { }
    }

    public static void save() {
        Properties properties = new Properties();
        SETTINGS.forEach((module, settings) -> settings.forEach(setting ->
            properties.setProperty(module + "." + setting.key(), setting.serialized())));
        try {
            Files.createDirectories(FILE.getParent());
            try (var writer = Files.newBufferedWriter(FILE)) {
                properties.store(writer, "BUSTPVP per-module settings");
            }
        } catch (IOException ignored) { }
    }
}
