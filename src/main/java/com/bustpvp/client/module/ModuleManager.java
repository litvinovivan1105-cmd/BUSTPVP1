package com.bustpvp.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

public final class ModuleManager {
    public enum Category {
        COMBAT("Combat"), VISUALS("Visuals"), MOVEMENT("Movement"),
        PLAYER("Player"), HUD("HUD"), OPTIMIZATION("Optimization"),
        WORLD("World"), MISC("Misc"), CONFIGS("Configs"), SETTINGS("Settings");

        private final String title;
        Category(String title) { this.title = title; }
        public String title() { return title; }
        public String russianTitle() {
            return switch (this) {
                case COMBAT -> "Бой";
                case VISUALS -> "Визуализация";
                case MOVEMENT -> "Передвижение";
                case PLAYER -> "Игрок";
                case HUD -> "Интерфейс";
                case OPTIMIZATION -> "Оптимизация";
                case WORLD -> "Мир";
                case MISC -> "Разное";
                case CONFIGS -> "Конфиги";
                case SETTINGS -> "Настройки";
            };
        }
    }

    public static final class ClientModule {
        private final String name;
        private final String description;
        private final Category category;
        private final boolean implemented;
        private boolean enabled;

        private ClientModule(String name, String description, Category category, boolean implemented) {
            this.name = name;
            this.description = description;
            this.category = category;
            this.implemented = implemented;
        }

        public String name() { return name; }
        public String description() { return description; }
        public String russianName() {
            return switch (name) {
                case "Fullbright" -> "Полная яркость";
                case "ToggleSprint" -> "Авто-бег";
                case "CommandSlots" -> "Слоты команд";
                case "AutoRespawn" -> "Авто-возрождение";
                case "AutoLeave" -> "Авто-выход";
                case "AutoWalk" -> "Авто-ходьба";
                case "AutoJump" -> "Авто-прыжок";
                case "AutoEat" -> "Авто-еда";
                case "AntiAFK" -> "Анти-АФК";
                case "KillAura" -> "Авто-атака";
                case "KillEffect" -> "Эффект убийства";
                case "TriggerBot" -> "Триггер-бот";
                case "ESPEntity" -> "ESP сущностей";
                case "StorageESP", "ChestESP" -> "ESP хранилищ";
                case "BlockESP" -> "ESP блоков";
                case "Tracers" -> "Трассеры";
                case "Chams" -> "Подсветка моделей";
                case "SkeletonESP" -> "ESP скелетов";
                case "LogoutSpots" -> "Места выхода игроков";
                case "Trajectories" -> "Траектории";
                case "HitParticles" -> "Частицы попаданий";
                case "Zoom" -> "Приближение";
                case "Crosshair" -> "Настраиваемый прицел";
                case "FreeLook" -> "Свободный обзор";
                case "Fog" -> "Туман";
                case "Aurora" -> "Северное сияние";
                case "RainEffects" -> "Эффекты дождя";
                case "SnowEffects" -> "Эффекты снега";
                case "Sunset" -> "Закат";
                case "DynamicLighting" -> "Динамическое освещение";
                case "Clouds3D" -> "Облака 3D";
                case "RealisticSun" -> "Реалистичное солнце";
                case "WetSurfaces" -> "Мокрые поверхности";
                case "Seasons" -> "Времена года";
                case "EnvironmentRain" -> "Атмосфера дождя";
                case "EnvironmentSnow" -> "Атмосфера снега";
                case "Keystrokes" -> "Экранные клавиши";
                case "ArmorHUD" -> "Броня на экране";
                case "TotemHUD" -> "Счётчик тотемов";
                case "PotionHUD" -> "Эффекты зелий";
                case "TargetHUD" -> "Информация о цели";
                case "PlayerRadar" -> "Радар игроков";
                case "ArrayList" -> "Список модулей";
                case "Watermark" -> "Логотип клиента";
                case "AutoTool" -> "Авто-инструмент";
                case "AutoArmor" -> "Авто-броня";
                case "AutoFish" -> "Авто-рыбалка";
                case "InventoryCleaner" -> "Очистка инвентаря";
                case "InventoryMove" -> "Движение с инвентарём";
                case "AutoReconnect" -> "Авто-переподключение";
                case "Waypoints" -> "Метки координат";
                case "OreESP" -> "ESP руд";
                case "CaveESP" -> "ESP пещер";
                case "ItemESP" -> "ESP предметов";
                case "ShulkerPreview" -> "Просмотр шалкера";
                case "ChunkBorders" -> "Границы чанков";
                case "AutoGG" -> "Авто-GG";
                case "AutoAccept" -> "Автопринятие";
                case "AutoCommand" -> "Авто-команды";
                case "ModuleSearch" -> "Поиск модулей";
                case "ColorSettings" -> "Настройка цветов";
                case "MenuAnimations" -> "Анимации меню";
                case "Notifications" -> "Уведомления";
                case "ConfigManager" -> "Менеджер конфигов";
                case "Language" -> "Язык";
                case "NoWeather" -> "Без погоды";
                case "PlayerArrows" -> "Стрелки игроков";
                case "AutoSprint" -> "Авто-бег";
                case "NoSlow" -> "Без замедления";
                case "Step" -> "Шаг";
                case "Spider" -> "Паук";
                case "SafeWalk" -> "Безопасный край";
                case "NoFall" -> "Без урона от падения";
                case "AntiHunger" -> "Анти-голод";
                case "AutoTotem" -> "Авто-тотем";
                case "AutoPotion" -> "Авто-зелья";
                case "Velocity" -> "Отбрасывание";
                case "Hitbox" -> "Хитбоксы";
                case "NameTags" -> "Имена над сущностями";
                case "ItemPhysics" -> "Физика предметов";
                case "AutoToolTip" -> "Подсказка предмета";
                case "ClockHUD" -> "Часы";
                case "CoordinatesHUD" -> "Координаты";
                case "FPSHUD" -> "Счётчик FPS";
                case "PingHUD" -> "Пинг";
                case "CompassHUD" -> "Компас";
                case "Speedometer" -> "Спидометр";
                case "AutoToolSwap" -> "Автосмена инструмента";
                case "ChestStealer" -> "Помощник сундуков";
                case "FastPlace" -> "Быстрая установка";
                case "FastBreak" -> "Быстрая добыча";
                case "AntiBlind" -> "Без ослепления";
                case "WeatherChanger" -> "Изменение погоды";
                case "TimeChanger" -> "Изменение времени";
                case "SpawnProximity" -> "Индикатор появления";
                case "SoundESP" -> "Звуковой ESP";
                case "FriendList" -> "Список друзей";
                case "EnemyList" -> "Список противников";
                default -> name;
            };
        }
        public String russianDescription() {
            return switch (name) {
                case "Fullbright" -> "Делает мир максимально ярким.";
                case "ToggleSprint" -> "Автоматически включает бег при движении вперёд.";
                case "CommandSlots" -> "10 слотов для команд, запускаемых клавишами.";
                case "AutoRespawn" -> "Автоматически возрождает игрока после смерти.";
                case "AutoWalk" -> "Автоматически удерживает движение вперёд.";
                case "AutoJump" -> "Автоматически прыгает, когда игрок на земле.";
                case "AutoEat" -> "Использует еду из руки при низком голоде.";
                case "AntiAFK" -> "Периодически прыгает, чтобы игрок не бездействовал.";
                case "KillAura" -> "Автоматически атакует ближайших игроков.";
                case "KillEffect" -> "Создаёт визуальные частицы при успешном попадании по цели.";
                case "TriggerBot" -> "Атакует игрока, на которого направлен прицел.";
                case "ESPEntity" -> "Подсвечивает игроков, мобов, животных, предметы и снаряды.";
                case "StorageESP", "ChestESP" -> "Подсвечивает сундуки, эндер-сундуки и бочки.";
                case "BlockESP" -> "Подсвечивает выбранные типы блоков.";
                case "Tracers" -> "Рисует линии к выбранным сущностям и предметам.";
                case "Chams" -> "Меняет отображение и цвет моделей сущностей.";
                case "SkeletonESP" -> "Показывает схему скелета игроков.";
                case "LogoutSpots" -> "Отмечает последнее известное место вышедшего игрока.";
                case "Trajectories" -> "Показывает предполагаемую траекторию снарядов.";
                case "HitParticles" -> "Добавляет визуальные частицы при попадании.";
                case "Zoom" -> "Приближает изображение камеры.";
                case "Crosshair" -> "Настраивает форму, размер и цвет прицела.";
                case "FreeLook" -> "Позволяет осматриваться независимо от направления движения.";
                case "Fog" -> "Настраивает дальность и цвет тумана.";
                case "Aurora" -> "Добавляет визуальный эффект северного сияния.";
                case "RainEffects" -> "Улучшает визуальное отображение дождя.";
                case "SnowEffects" -> "Улучшает визуальное отображение снегопада.";
                case "Sunset" -> "Меняет цвета и атмосферу заката.";
                case "DynamicLighting" -> "Добавляет свет вокруг предметов, излучающих свет.";
                case "Clouds3D" -> "Добавляет объёмные облака с настройками высоты и плотности.";
                case "RealisticSun" -> "Добавляет свечение и лучи солнца.";
                case "WetSurfaces" -> "Добавляет блеск, отражения и лужи на поверхностях.";
                case "Seasons" -> "Меняет оформление мира на весну, лето, осень или зиму.";
                case "EnvironmentRain" -> "Добавляет атмосферные эффекты дождливой погоды.";
                case "EnvironmentSnow" -> "Добавляет снежную атмосферу и визуальное накопление снега.";
                case "Keystrokes" -> "Показывает на экране нажатые клавиши движения.";
                case "ArmorHUD" -> "Показывает надетую броню и её прочность.";
                case "TotemHUD" -> "Показывает количество тотемов в инвентаре.";
                case "PotionHUD" -> "Показывает активные эффекты зелий и время действия.";
                case "TargetHUD" -> "Показывает имя и здоровье сущности под прицелом.";
                case "PlayerRadar" -> "Показывает ближайших игроков на радаре.";
                case "ArrayList" -> "Показывает список включённых модулей.";
                case "Watermark" -> "Отображает логотип BUSTPVP на экране.";
                case "AutoTool" -> "Выбирает подходящий инструмент для добычи блока.";
                case "AutoArmor" -> "Автоматически надевает броню в пустые слоты, не снимая уже надетую.";
                case "AutoFish" -> "Следит за поплавком, подсечкой и повторным забросом удочки.";
                case "InventoryCleaner" -> "Помогает убирать ненужные предметы из инвентаря.";
                case "InventoryMove" -> "Позволяет двигаться, когда открыт инвентарь.";
                case "AutoReconnect" -> "Пытается подключиться снова после разрыва соединения.";
                case "Waypoints" -> "Сохраняет и показывает координатные метки.";
                case "OreESP" -> "Подсвечивает выбранные виды руды.";
                case "CaveESP" -> "Выделяет пространства пещер.";
                case "ItemESP" -> "Отдельно подсвечивает предметы, лежащие на земле.";
                case "ShulkerPreview" -> "Показывает содержимое шалкерового ящика.";
                case "ChunkBorders" -> "Отображает границы чанков.";
                case "AutoGG" -> "Отправляет заданное сообщение после матча.";
                case "AutoAccept" -> "Принимает распознанные запросы телепортации из чата командой /tpaccept.";
                case "AutoCommand" -> "Запускает заданные команды по нажатию клавиш.";
                case "ModuleSearch" -> "Позволяет находить модули по названию.";
                case "ColorSettings" -> "Позволяет менять цвета меню и модулей.";
                case "MenuAnimations" -> "Настраивает анимации интерфейса.";
                case "Notifications" -> "Настраивает уведомления о включении модулей.";
                case "AutoLeave" -> "Отключается от сервера при критически низком здоровье.";
                case "ConfigManager" -> "Сохраняет и загружает настройки клиента.";
                case "Language" -> "Выбирает язык интерфейса.";
                case "NoWeather" -> "Скрывает визуальные эффекты дождя, снега и грозы только на клиенте.";
                case "PlayerArrows" -> "Показывает направление на игроков в радиусе до 128 блоков.";
                case "AutoSprint" -> "Автоматически включает бег при движении.";
                case "NoSlow" -> "Настройки замедления движения при отдельных действиях.";
                case "Step" -> "Настройка высоты шага.";
                case "Spider" -> "Визуально и функционально помогает при подъёме по стенам.";
                case "SafeWalk" -> "Помогает не сойти с края блока.";
                case "NoFall" -> "Настройки поведения при падении; сервер может не поддерживать эффект.";
                case "AntiHunger" -> "Настройки расхода голода.";
                case "AutoTotem" -> "Перекладывает тотем во вторую руку при заданных условиях.";
                case "AutoPotion" -> "Использует выбранные зелья по настройкам.";
                case "Velocity" -> "Настройки отображения и обработки отбрасывания.";
                case "NameTags" -> "Улучшает подписи над сущностями.";
                case "ItemPhysics" -> "Меняет визуальное поведение выброшенных предметов.";
                case "ClockHUD" -> "Показывает игровые часы.";
                case "CoordinatesHUD" -> "Показывает координаты и направление игрока.";
                case "FPSHUD" -> "Показывает частоту кадров.";
                case "PingHUD" -> "Показывает задержку соединения.";
                case "CompassHUD" -> "Показывает стороны света.";
                case "Speedometer" -> "Показывает скорость движения.";
                case "AutoToolSwap" -> "Подбирает инструмент под блок.";
                case "ChestStealer" -> "Помогает переносить предметы из контейнеров.";
                case "FastPlace" -> "Настройки задержки установки блоков.";
                case "FastBreak" -> "Настройки задержки разрушения блоков.";
                case "AntiBlind" -> "Уменьшает выбранные эффекты экрана.";
                case "WeatherChanger" -> "Меняет отображение погоды локально.";
                case "TimeChanger" -> "Меняет отображение времени мира локально.";
                case "SpawnProximity" -> "Показывает индикаторы появления сущностей.";
                case "SoundESP" -> "Показывает направление выбранных звуков.";
                case "FriendList" -> "Хранит список доверенных игроков.";
                case "EnemyList" -> "Хранит список отмеченных игроков.";
                default -> description;
            };
        }
        public Category category() { return category; }
        public boolean implemented() { return implemented; }
        public boolean enabled() { return enabled; }

        public void toggle() {
            if (implemented) {
                enabled = !enabled;
                saveStates();
                ClientModule notifications = ModuleManager.getModule("Notifications");
                MinecraftClient client = MinecraftClient.getInstance();
                if (notifications != null && notifications.enabled() && client.player != null
                    && ModuleSettings.bool("Notifications", "chatMessages", true)) {
                    client.player.sendMessage(net.minecraft.text.Text.literal(
                        "§b[BUSTPVP] §f" + russianName() + (enabled ? " §aвключён" : " §cвыключен")), false);
                }
            }
        }

        public void setEnabled(boolean value) { if (implemented) enabled = value; }
    }

    private static final List<ClientModule> MODULES = new ArrayList<>();
    private static double previousGamma = 1.0;
    private static boolean fullbrightApplied;
    private static int previousFov = 70;
    private static boolean zoomApplied;
    private static int antiAfkTicks;
    private static int autoRespawnTicks;
    private static boolean autoLeaveTriggered;
    private static int stepCooldownTicks;
    private static int autoJumpCooldownTicks;
    private static int autoToolPreviousSlot = -1;
    private static int autoToolChosenSlot = -1;
    private static final Path STATE_FILE = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-modules.properties");

    public static void saveStates() {
        Properties properties = new Properties();
        for (ClientModule module : MODULES) properties.setProperty(module.name(), Boolean.toString(module.enabled()));
        try {
            Files.createDirectories(STATE_FILE.getParent());
            try (var writer = Files.newBufferedWriter(STATE_FILE)) { properties.store(writer, "BUSTPVP module states"); }
        } catch (IOException ignored) { }
    }

    public static void loadStates() {
        if (!Files.exists(STATE_FILE)) return;
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(STATE_FILE)) {
            properties.load(reader);
            for (ClientModule module : MODULES) module.setEnabled(Boolean.parseBoolean(properties.getProperty(module.name(), "false")));
        } catch (IOException ignored) { }
    }


    private ModuleManager() {}

    public static void registerDefaults() {
        if (!MODULES.isEmpty()) return;
        MODULES.add(new ClientModule("Fullbright", "Maximum world brightness", Category.VISUALS, true));
        MODULES.add(new ClientModule("ToggleSprint", "Automatically sprint while moving forward", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("CommandSlots", "10 customizable command hotkeys", Category.MISC, true));
        MODULES.add(new ClientModule("AutoRespawn", "Automatically respawn after death", Category.PLAYER, true));
        MODULES.add(new ClientModule("AutoLeave", "Disconnect when health reaches a critical threshold", Category.PLAYER, true));
        MODULES.add(new ClientModule("AutoWalk", "Hold forward automatically", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("AutoJump", "Jump automatically while moving", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("AutoEat", "Use food from the main hand when hungry", Category.PLAYER, true));
        MODULES.add(new ClientModule("AntiAFK", "Periodically jump to prevent idle timeout", Category.MISC, true));
        MODULES.add(new ClientModule("KillAura", "Automatically attack nearby players", Category.COMBAT, true));
        MODULES.add(new ClientModule("KillEffect", "Visual critical-hit particles on attack", Category.COMBAT, true));
        MODULES.add(new ClientModule("TriggerBot", "Attack a player under the crosshair", Category.COMBAT, true));
        // Visuals — planned modules (shown as Coming soon until their rendering is implemented)
        MODULES.add(new ClientModule("ESPEntity", "Highlight players, mobs, animals, dropped items and projectiles; separate colors and range", Category.VISUALS, true));
        MODULES.add(new ClientModule("StorageESP", "Highlight nearby chests, ender chests and barrels", Category.VISUALS, true));
        MODULES.add(new ClientModule("ChestESP", "Highlight nearby chests and containers", Category.VISUALS, true));
        MODULES.add(new ClientModule("BlockESP", "Highlight selected block types", Category.VISUALS, false));
        MODULES.add(new ClientModule("Tracers", "Draw screen-space lines to selected players and dropped items", Category.VISUALS, true));
        MODULES.add(new ClientModule("Chams", "Colored entity model rendering", Category.VISUALS, false));
        MODULES.add(new ClientModule("SkeletonESP", "Display player skeleton overlays", Category.VISUALS, false));
        MODULES.add(new ClientModule("LogoutSpots", "Mark the last known positions of disconnected players", Category.VISUALS, false));
        MODULES.add(new ClientModule("Trajectories", "Preview projectile trajectories", Category.VISUALS, false));
        MODULES.add(new ClientModule("HitParticles", "Custom hit particle effects", Category.VISUALS, false));
        MODULES.add(new ClientModule("Zoom", "Camera zoom", Category.VISUALS, true));
        MODULES.add(new ClientModule("Crosshair", "Configurable crosshair shape, size and color", Category.VISUALS, true));
        MODULES.add(new ClientModule("FreeLook", "Look around independently of movement direction", Category.VISUALS, false));
        MODULES.add(new ClientModule("Fog", "Custom fog distance and color", Category.VISUALS, false));
        MODULES.add(new ClientModule("SkyShader", "Custom sky colors, stars and atmosphere", Category.VISUALS, true));
        MODULES.add(new ClientModule("Aurora", "Northern lights sky effect", Category.VISUALS, false));
        MODULES.add(new ClientModule("RainEffects", "Enhanced rain visuals", Category.VISUALS, false));
        MODULES.add(new ClientModule("SnowEffects", "Enhanced snowfall visuals", Category.VISUALS, false));
        MODULES.add(new ClientModule("Sunset", "Custom sunset colors and atmosphere", Category.VISUALS, false));
        MODULES.add(new ClientModule("DynamicLighting", "Dynamic light around light-emitting items", Category.VISUALS, false));
        MODULES.add(new ClientModule("Clouds3D", "Volumetric 3D clouds with height, density and speed settings", Category.VISUALS, false));
        MODULES.add(new ClientModule("RealisticSun", "Sun glow, rays and lighting controls", Category.VISUALS, false));
        MODULES.add(new ClientModule("WetSurfaces", "Wet block sheen, reflections and puddle effects", Category.VISUALS, false));
        MODULES.add(new ClientModule("Seasons", "Spring, summer, autumn and winter environment themes", Category.VISUALS, false));
        MODULES.add(new ClientModule("EnvironmentRain", "Environment rain atmosphere and weather effects", Category.VISUALS, false));
        MODULES.add(new ClientModule("EnvironmentSnow", "Environment snow atmosphere and accumulation visuals", Category.VISUALS, false));

        // HUD
        MODULES.add(new ClientModule("Keystrokes", "Show pressed movement keys", Category.HUD, true));
        MODULES.add(new ClientModule("ArmorHUD", "Show equipped armor and durability", Category.HUD, true));
        MODULES.add(new ClientModule("TotemHUD", "Show totem count", Category.HUD, true));
        MODULES.add(new ClientModule("PotionHUD", "Show active potion effects and timers", Category.HUD, true));
        MODULES.add(new ClientModule("TargetHUD", "Show information about the current target", Category.HUD, true));
        MODULES.add(new ClientModule("PlayerRadar", "Radar for nearby players", Category.HUD, true));
        MODULES.add(new ClientModule("ArrayList", "List enabled modules on screen", Category.HUD, true));
        MODULES.add(new ClientModule("Watermark", "BUSTPVP client logo overlay", Category.HUD, true));

        // Player
        MODULES.add(new ClientModule("AutoTool", "Automatically select a suitable tool", Category.PLAYER, true));
        MODULES.add(new ClientModule("AutoArmor", "Automatically fill empty armor slots from inventory", Category.PLAYER, true));
        MODULES.add(new ClientModule("AutoFish", "Automatically reel in caught fish and cast again", Category.PLAYER, true));
        MODULES.add(new ClientModule("InventoryCleaner", "Sort and clean unwanted inventory items", Category.PLAYER, false));
        MODULES.add(new ClientModule("InventoryMove", "Allow movement while inventory screens are open", Category.PLAYER, false));
        MODULES.add(new ClientModule("AutoReconnect", "Reconnect after disconnect", Category.PLAYER, false));

        // World
        MODULES.add(new ClientModule("Waypoints", "Save and display world coordinates", Category.WORLD, true));
        MODULES.add(new ClientModule("OreESP", "Highlight nearby diamond, ancient debris, emerald, gold and iron ores", Category.WORLD, true));
        MODULES.add(new ClientModule("CaveESP", "Highlight cave spaces", Category.WORLD, false));
        MODULES.add(new ClientModule("ItemESP", "Highlight dropped items independently", Category.WORLD, true));
        MODULES.add(new ClientModule("ShulkerPreview", "Preview shulker box contents", Category.WORLD, false));
        MODULES.add(new ClientModule("ChunkBorders", "Display chunk boundaries", Category.WORLD, true));

        // Misc
        MODULES.add(new ClientModule("AutoGG", "Send GG after a victory message", Category.MISC, true));
        MODULES.add(new ClientModule("AutoAccept", "Automatically accept incoming teleport requests", Category.MISC, true));
        MODULES.add(new ClientModule("AutoCommand", "Configure ten command slots with .ac commands", Category.MISC, true));

        // Settings / interface
        MODULES.add(new ClientModule("ModuleSearch", "Search modules by name", Category.SETTINGS, true));
        MODULES.add(new ClientModule("ColorSettings", "Click the top accent strip to cycle five interface colors", Category.SETTINGS, true));
        MODULES.add(new ClientModule("MenuAnimations", "Animate the click GUI opening with a subtle slide", Category.SETTINGS, true));
        MODULES.add(new ClientModule("Notifications", "Configure module notifications", Category.SETTINGS, true));
        MODULES.add(new ClientModule("ConfigManager", "Save and load client configurations", Category.CONFIGS, true));
        MODULES.add(new ClientModule("Language", "Russian and English interface translations", Category.SETTINGS, false));

        // Extended module pack — visible in ClickGUI, implementation is explicitly marked as planned.
        MODULES.add(new ClientModule("NoWeather", "Hide rain, snow and thunder visuals locally", Category.VISUALS, false));
        MODULES.add(new ClientModule("PlayerArrows", "Show directional arrows to players within 128 blocks", Category.HUD, true));
        MODULES.add(new ClientModule("AutoSprint", "Automatically sprint while moving", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("NoSlow", "Reduce movement slowdown from selected actions", Category.MOVEMENT, false));
        MODULES.add(new ClientModule("Step", "Adjust step height for easier climbing", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("Spider", "Climb certain walls", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("SafeWalk", "Prevent walking off block edges", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("NoFall", "Reduce fall damage where supported by the server", Category.MOVEMENT, false));
        MODULES.add(new ClientModule("AntiHunger", "Reduce unnecessary hunger use", Category.PLAYER, false));
        MODULES.add(new ClientModule("AutoTotem", "Move a totem into the offhand when needed", Category.COMBAT, true));
        MODULES.add(new ClientModule("AutoPotion", "Use configured potions in suitable situations", Category.COMBAT, false));
        MODULES.add(new ClientModule("Velocity", "Configure client-side knockback presentation", Category.COMBAT, false));
        MODULES.add(new ClientModule("Hitbox", "Show configurable entity hitbox overlays", Category.VISUALS, true));
        MODULES.add(new ClientModule("NameTags", "Enhanced entity name labels", Category.VISUALS, false));
        MODULES.add(new ClientModule("ItemPhysics", "Enhanced dropped-item presentation", Category.VISUALS, false));
        MODULES.add(new ClientModule("ClockHUD", "Display an in-game clock", Category.HUD, true));
        MODULES.add(new ClientModule("CoordinatesHUD", "Display player coordinates and direction", Category.HUD, true));
        MODULES.add(new ClientModule("FPSHUD", "Display current frames per second", Category.HUD, true));
        MODULES.add(new ClientModule("PingHUD", "Display connection latency", Category.HUD, true));
        MODULES.add(new ClientModule("CompassHUD", "Display cardinal direction", Category.HUD, true));
        MODULES.add(new ClientModule("Speedometer", "Display current movement speed", Category.HUD, true));
        MODULES.add(new ClientModule("AutoToolSwap", "Switch tools based on the targeted block", Category.PLAYER, true));
        MODULES.add(new ClientModule("ChestStealer", "Assist with transferring container contents", Category.PLAYER, false));
        MODULES.add(new ClientModule("FastPlace", "Adjust local block placement delay", Category.PLAYER, false));
        MODULES.add(new ClientModule("FastBreak", "Adjust local block breaking delay", Category.PLAYER, false));
        MODULES.add(new ClientModule("AntiBlind", "Reduce selected screen overlay effects", Category.VISUALS, false));
        MODULES.add(new ClientModule("WeatherChanger", "Locally customize visible weather", Category.WORLD, false));
        MODULES.add(new ClientModule("TimeChanger", "Locally customize visible world time", Category.WORLD, false));
        MODULES.add(new ClientModule("SpawnProximity", "Show nearby entity spawn indicators", Category.WORLD, false));
        MODULES.add(new ClientModule("SoundESP", "Visualize the direction of selected sounds", Category.VISUALS, false));
        MODULES.add(new ClientModule("FriendList", "Manage trusted player names", Category.MISC, true));
        MODULES.add(new ClientModule("EnemyList", "Manage marked player names", Category.MISC, true));
        MODULES.add(new ClientModule("AutoToolTip", "Show extra item information in tooltips", Category.HUD, true));
    }

    public static List<ClientModule> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<ClientModule> inCategory(Category category) {
        return MODULES.stream().filter(module -> module.category() == category).toList();
    }

    public static ClientModule getModule(String name) {
        return MODULES.stream().filter(module -> module.name().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    private static void spawnKillEffect(MinecraftClient client, Entity target) {
        ClientModule effect = getModule("KillEffect");
        if (effect == null || !effect.enabled() || client.world == null) return;
        var random = client.world.getRandom();
        for (int i = 0; i < 10; i++) {
            double x = target.getX() + (random.nextDouble() - 0.5) * target.getWidth();
            double y = target.getBodyY(0.5) + random.nextDouble() * target.getHeight() * 0.5;
            double z = target.getZ() + (random.nextDouble() - 0.5) * target.getWidth();
            client.particleManager.addParticle(net.minecraft.particle.ParticleTypes.CRIT,
                x, y, z,
                (random.nextDouble() - 0.5) * 0.12,
                random.nextDouble() * 0.16,
                (random.nextDouble() - 0.5) * 0.12);
        }
    }

    public static void onClientTick(MinecraftClient client) {
        ClientModule fullbright = getModule("Fullbright");
        boolean shouldBeBright = fullbright != null && fullbright.enabled() && client.options != null;
        if (shouldBeBright) {
            if (!fullbrightApplied) {
                previousGamma = client.options.getGamma().getValue();
                fullbrightApplied = true;
            }
            client.options.getGamma().setValue(ModuleSettings.number("Fullbright", "gamma", 16.0));
        } else if (fullbrightApplied && client.options != null) {
            client.options.getGamma().setValue(previousGamma);
            fullbrightApplied = false;
        }

        ClientModule toggleSprint = getModule("ToggleSprint");
        ClientModule autoSprint = getModule("AutoSprint");
        ClientModule autoWalk = getModule("AutoWalk");
        ClientModule autoJump = getModule("AutoJump");
        ClientModule autoRespawn = getModule("AutoRespawn");
        ClientModule autoEat = getModule("AutoEat");
        ClientModule antiAfk = getModule("AntiAFK");
        ClientModule killAura = getModule("KillAura");
        ClientModule triggerBot = getModule("TriggerBot");
        
        ClientModule zoom = getModule("Zoom");
        if (client.options != null) {
            if (zoom != null && zoom.enabled()) {
                if (!zoomApplied) {
                    previousFov = client.options.getFov().getValue();
                    zoomApplied = true;
                }
                int targetFov = (int) ModuleSettings.number("Zoom", "fov", 30);
                int currentFov = client.options.getFov().getValue();
                if ("Плавная".equals(ModuleSettings.mode("Zoom", "smooth", "Плавная"))) {
                    int difference = targetFov - currentFov;
                    int step = Math.max(1, (int) Math.ceil(Math.abs(difference) * 0.25));
                    currentFov += Integer.signum(difference) * Math.min(Math.abs(difference), step);
                    client.options.getFov().setValue(currentFov);
                } else {
                    client.options.getFov().setValue(targetFov);
                }
            } else if (zoomApplied) {
                client.options.getFov().setValue(previousFov);
                zoomApplied = false;
            }
        }

        ClientModule autoTotem = getModule("AutoTotem");
        double totemHealthThreshold = ModuleSettings.number("AutoTotem", "healthThreshold", 20.0);
        if (autoTotem != null && autoTotem.enabled() && client.player != null
            && client.interactionManager != null && client.currentScreen == null
            && client.player.getHealth() <= totemHealthThreshold
            && !client.player.getOffHandStack().isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) {
            int totemSlot = -1;
            for (int slot = 0; slot < 36; slot++) {
                if (client.player.getInventory().getStack(slot).isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) {
                    totemSlot = slot < 9 ? 36 + slot : slot;
                    break;
                }
            }
            if (totemSlot >= 0) {
                client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                    totemSlot, 40, SlotActionType.SWAP, client.player);
            }
        }

        ClientModule autoArmor = getModule("AutoArmor");
        if (autoArmor != null && autoArmor.enabled() && client.player != null
            && client.interactionManager != null && client.currentScreen == null) {
            // Fill empty armor slots without replacing currently equipped gear.
            for (int inventorySlot = 0; inventorySlot < 36; inventorySlot++) {
                ItemStack stack = client.player.getInventory().getStack(inventorySlot);
                if (stack.isEmpty()) continue;
                var equippable = stack.get(DataComponentTypes.EQUIPPABLE);
                if (equippable == null) continue;
                int armorSlot = switch (equippable.slot()) {
                    case HEAD -> 5;
                    case CHEST -> 6;
                    case LEGS -> 7;
                    case FEET -> 8;
                    default -> -1;
                };
                if (armorSlot < 0 || !client.player.playerScreenHandler.getSlot(armorSlot).getStack().isEmpty()) continue;
                int handlerSlot = inventorySlot < 9 ? 36 + inventorySlot : inventorySlot;
                client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                    handlerSlot, 0, SlotActionType.PICKUP, client.player);
                client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                    armorSlot, 0, SlotActionType.PICKUP, client.player);
                client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                    handlerSlot, 0, SlotActionType.PICKUP, client.player);
                break;
            }
        }

        ClientModule autoTool = getModule("AutoTool");
        ClientModule autoToolSwap = getModule("AutoToolSwap");
        boolean toolSwapEnabled = (autoTool != null && autoTool.enabled())
            || (autoToolSwap != null && autoToolSwap.enabled());
        boolean miningBlock = toolSwapEnabled && client.player != null
            && client.world != null && client.options != null
            && client.currentScreen == null && client.options.attackKey.isPressed()
            && client.crosshairTarget instanceof BlockHitResult;
        if (miningBlock) {
            BlockHitResult blockHit = (BlockHitResult) client.crosshairTarget;
            var state = client.world.getBlockState(blockHit.getBlockPos());
            int currentSlot = client.player.getInventory().getSelectedSlot();
            int bestSlot = currentSlot;
            float bestSpeed = client.player.getInventory().getStack(bestSlot).getMiningSpeedMultiplier(state);
            for (int slot = 0; slot < 9; slot++) {
                ItemStack stack = client.player.getInventory().getStack(slot);
                float speed = stack.getMiningSpeedMultiplier(state);
                if (speed > bestSpeed) {
                    bestSpeed = speed;
                    bestSlot = slot;
                }
            }
            if (bestSlot != currentSlot) {
                if (autoToolPreviousSlot < 0) autoToolPreviousSlot = currentSlot;
                autoToolChosenSlot = bestSlot;
                client.player.getInventory().setSelectedSlot(bestSlot);
            }
        } else if (client.player != null && autoToolPreviousSlot >= 0) {
            // Restore even if the module was switched off while mining.
            // Do not override a manual hotbar change made by the player.
            boolean restore = ModuleSettings.bool("AutoTool", "restoreSlot", true)
                || ModuleSettings.bool("AutoToolSwap", "restoreSlot", true);
            if (restore && client.player.getInventory().getSelectedSlot() == autoToolChosenSlot) {
                client.player.getInventory().setSelectedSlot(autoToolPreviousSlot);
            }
            autoToolPreviousSlot = -1;
            autoToolChosenSlot = -1;
        }

        ClientModule safeWalk = getModule("SafeWalk");
        ClientModule spider = getModule("Spider");
        ClientModule step = getModule("Step");
        if (client.player != null && client.options != null && client.currentScreen == null) {
            boolean physicalSneak = InputUtil.isKeyPressed(client.getWindow(),
                client.options.sneakKey.getDefaultKey().getCode());
            boolean safeWalkActive = safeWalk != null && safeWalk.enabled()
                && (!ModuleSettings.bool("SafeWalk", "onlyOnGround", true) || client.player.isOnGround());
            client.options.sneakKey.setPressed(physicalSneak || safeWalkActive);

            if (spider != null && spider.enabled() && client.player.horizontalCollision) {
                var velocity = client.player.getVelocity();
                double climb = ModuleSettings.number("Spider", "climbSpeed", 0.20);
                if (velocity.y < climb) client.player.setVelocity(velocity.x, climb, velocity.z);
            }

            if (step != null && step.enabled() && client.player.isOnGround()
                && client.player.horizontalCollision && stepCooldownTicks <= 0) {
                double height = ModuleSettings.number("Step", "height", 1.0);
                double jumpVelocity = Math.sqrt(2.0 * 0.08 * height);
                var velocity = client.player.getVelocity();
                client.player.setVelocity(velocity.x, jumpVelocity, velocity.z);
                stepCooldownTicks = (int) ModuleSettings.number("Step", "cooldownTicks", 4);
            }
        } else if (client.options != null) {
            boolean physicalSneak = InputUtil.isKeyPressed(client.getWindow(),
                client.options.sneakKey.getDefaultKey().getCode());
            client.options.sneakKey.setPressed(physicalSneak);
        }
        if (stepCooldownTicks > 0) stepCooldownTicks--;

        if (client.options != null) {
            boolean walking = autoWalk != null && autoWalk.enabled()
                && client.player != null && client.currentScreen == null;
            boolean physicalForward = InputUtil.isKeyPressed(client.getWindow(),
                client.options.forwardKey.getDefaultKey().getCode());
            client.options.forwardKey.setPressed(walking || physicalForward);

            boolean physicalJump = InputUtil.isKeyPressed(client.getWindow(),
                client.options.jumpKey.getDefaultKey().getCode());
            boolean autoJumpEnabled = autoJump != null && autoJump.enabled()
                && client.player != null && client.currentScreen == null;
            if (!autoJumpEnabled) autoJumpCooldownTicks = 0;
            else if (autoJumpCooldownTicks > 0) autoJumpCooldownTicks--;
            boolean jumping = autoJumpEnabled && client.player.isOnGround()
                && autoJumpCooldownTicks <= 0;
            if (jumping) {
                autoJumpCooldownTicks = (int) ModuleSettings.number("AutoJump", "jumpDelay", 1);
            }
            boolean antiAfkJump = false;
            if (antiAfk != null && antiAfk.enabled() && client.player != null
                && client.currentScreen == null) {
                antiAfkTicks++;
                int intervalTicks = (int) ModuleSettings.number("AntiAFK", "intervalSeconds", 240) * 20;
                if (antiAfkTicks >= Math.max(20, intervalTicks)) {
                    antiAfkTicks = 0;
                    String action = ModuleSettings.mode("AntiAFK", "action", "Прыжок");
                    if (action.equals("Поворот") || action.equals("Прыжок и поворот")) {
                        client.player.setYaw(client.player.getYaw() + 12.0F);
                    }
                    if (action.equals("Прыжок") || action.equals("Прыжок и поворот")) {
                        antiAfkJump = client.player.isOnGround();
                    }
                }
            } else {
                antiAfkTicks = 0;
            }
            client.options.jumpKey.setPressed(physicalJump || jumping || antiAfkJump);

            if (client.player != null) {
                boolean sprintModuleEnabled = (toggleSprint != null && toggleSprint.enabled())
                    || (autoSprint != null && autoSprint.enabled());
                boolean movingForward = client.player.forwardSpeed > 0.0F;
                boolean movingAnyDirection = movingForward || Math.abs(client.player.sidewaysSpeed) > 0.01F;
                boolean alwaysMode = (autoSprint != null && autoSprint.enabled()
                    && "Всегда при движении".equals(ModuleSettings.mode("AutoSprint", "sprintMode", "Обычный")))
                    || (toggleSprint != null && toggleSprint.enabled()
                    && "Удерживать".equals(ModuleSettings.mode("ToggleSprint", "sprintMode", "Обычный")));
                boolean stopWhileUsing = autoSprint != null && autoSprint.enabled()
                    && ModuleSettings.bool("AutoSprint", "stopWhileUsing", true)
                    && client.player.isUsingItem();
                boolean sprint = sprintModuleEnabled && (alwaysMode ? movingAnyDirection : movingForward)
                    && !stopWhileUsing && !client.player.isSneaking()
                    && client.player.getHungerManager().getFoodLevel() > 6;
                if (sprintModuleEnabled) {
                    // Keep the user's physical sprint key functional while the module is enabled.
                    boolean physicalSprint = InputUtil.isKeyPressed(client.getWindow(),
                        client.options.sprintKey.getDefaultKey().getCode());
                    client.options.sprintKey.setPressed(physicalSprint || sprint);
                }
            }
        }

        if (client.player != null && client.world != null && client.interactionManager != null
            && client.currentScreen == null) {
            if (killAura != null && killAura.enabled()) {
                PlayerEntity target = null;
                double bestDistance = 4.0;
                for (PlayerEntity candidate : client.world.getPlayers()) {
                    if (candidate == client.player || candidate.isDead() || candidate.isSpectator()) continue;
                    double distance = client.player.distanceTo(candidate);
                    if (distance <= bestDistance) {
                        bestDistance = distance;
                        target = candidate;
                    }
                }
                if (target != null) {
                    Vec3d delta = target.getEyePos().subtract(client.player.getEyePos());
                    double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                    client.player.setYaw((float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0));
                    client.player.setPitch((float) -Math.toDegrees(Math.atan2(delta.y, horizontal)));
                    if (client.player.getAttackCooldownProgress(0.0F) >= 1.0F) {
                        client.interactionManager.attackEntity(client.player, target);
                        spawnKillEffect(client, target);
                        client.player.swingHand(Hand.MAIN_HAND);
                    }
                }
            }

            if (triggerBot != null && triggerBot.enabled()
                && client.crosshairTarget instanceof EntityHitResult hit) {
                Entity target = hit.getEntity();
                if (target instanceof PlayerEntity playerTarget && playerTarget != client.player
                    && !playerTarget.isDead() && !playerTarget.isSpectator()
                    && client.player.getAttackCooldownProgress(0.0F) >= 1.0F) {
                    client.interactionManager.attackEntity(client.player, playerTarget);
                    spawnKillEffect(client, playerTarget);
                    client.player.swingHand(Hand.MAIN_HAND);
                }
            }
        }

        int autoEatThreshold = (int) ModuleSettings.number("AutoEat", "foodLevel", 17);
        boolean autoEatSafe = true;
        if (client.player != null && client.world != null
            && ModuleSettings.bool("AutoEat", "onlyWhenSafe", false)) {
            autoEatSafe = client.player.isOnGround()
                && client.world.getEntitiesByClass(net.minecraft.entity.mob.HostileEntity.class,
                    client.player.getBoundingBox().expand(8.0), net.minecraft.entity.mob.HostileEntity::isAlive).isEmpty();
        }
        if (autoEat != null && autoEat.enabled() && client.player != null
            && client.options != null && client.currentScreen == null && autoEatSafe
            && client.player.getHungerManager().getFoodLevel() <= autoEatThreshold
            && (client.player.getMainHandStack().get(DataComponentTypes.FOOD) != null
                || (ModuleSettings.bool("AutoEat", "allowOffhand", true)
                    && client.player.getOffHandStack().get(DataComponentTypes.FOOD) != null))) {
            client.options.useKey.setPressed(true);
        } else if (client.options != null) {
            boolean physicalUse = InputUtil.isKeyPressed(client.getWindow(),
                client.options.useKey.getDefaultKey().getCode());
            client.options.useKey.setPressed(physicalUse);
        }

        // The vanilla death screen is normally open while the player is dead.
        // Do not require currentScreen == null here, otherwise AutoRespawn never fires.
        if (autoRespawn != null && autoRespawn.enabled() && client.player != null
            && client.player.isDead()) {
            autoRespawnTicks++;
            int delay = (int) ModuleSettings.number("AutoRespawn", "delayTicks", 0);
            if (autoRespawnTicks >= delay) {
                client.player.requestRespawn();
                autoRespawnTicks = 0;
            }
        } else {
            autoRespawnTicks = 0;
        }

        ClientModule autoLeave = getModule("AutoLeave");
        if (autoLeave != null && autoLeave.enabled() && client.player != null
            && client.getNetworkHandler() != null) {
            double threshold = ModuleSettings.number("AutoLeave", "healthThreshold", 4.0);
            if (client.player.getHealth() <= threshold && !autoLeaveTriggered) {
                autoLeaveTriggered = true;
                client.getNetworkHandler().getConnection().disconnect(
                    net.minecraft.text.Text.literal("BUSTPVP: критически низкое здоровье"));
            } else if (client.player.getHealth() > threshold) {
                autoLeaveTriggered = false;
            }
        } else {
            autoLeaveTriggered = false;
        }
    }
}
